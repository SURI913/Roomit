package com.ssafy.roomit.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ssafy.roomit.config.GeminiProperties;
import com.ssafy.roomit.dto.request.RecommendRequest;
import com.ssafy.roomit.dto.response.RecommendResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
public class RecommendService {

    private final JdbcTemplate jdbc;
    private final GeminiProperties gemini;
    private final ObjectMapper om;
    private final RestClient restClient;

    public RecommendService(JdbcTemplate jdbc, GeminiProperties gemini, ObjectMapper om) {
        this.jdbc = jdbc;
        this.gemini = gemini;
        this.om = om;
        SimpleClientHttpRequestFactory f = new SimpleClientHttpRequestFactory();
        f.setConnectTimeout(5_000);
        f.setReadTimeout(gemini.getTimeoutSeconds() * 1_000);
        this.restClient = RestClient.builder().requestFactory(f).build();
    }

    /**
     * category: 화면에 보여 줄 분류(소파, 책상, 조명 등), names: 대·중·소분류 이름 전부(필요한 가구 매칭용)
     */
    record Product(Long id, String name, String category, List<String> names, String path,
                   String description, Long price, String imageUrl) {}

    public RecommendResponse recommend(RecommendRequest req) {
        List<Product> catalog = loadCatalog(req);
        List<String> needs = req.getFurnitureNeeds() == null ? List.of()
                : req.getFurnitureNeeds().stream().filter(n -> n != null && !n.isBlank()).map(String::trim).toList();

        // 필요한 가구를 골랐으면 그 종류만 후보로 둡니다. 쿠션·조명 같은 다른 종류로 대신 채우지 않습니다.
        // 예산 안에 그 종류가 없으면 "없다"고 안내하고, 같은 종류 중 예산에 가까운 상품을 함께 보여 줍니다.
        String note = "";
        List<RecommendResponse.Item> overBudget = List.of();
        if (!needs.isEmpty()) {
            List<Product> wanted = catalog.stream().filter(p -> matches(p, needs)).toList();
            List<String> missing = needs.stream()
                    .filter(n -> wanted.stream().noneMatch(p -> p.names().contains(n)))
                    .toList();
            if (!missing.isEmpty()) {
                int perNeed = Math.max(1, (int) Math.ceil(req.getCount() / (double) needs.size()));
                OutOfBudget out = outOfBudget(req, missing, perNeed);
                note = out.note();
                overBudget = out.items();
            }
            if (wanted.isEmpty()) {
                List<RecommendResponse.Item> items = overBudget.stream().limit(req.getCount()).toList();
                return new RecommendResponse(note, items, "FALLBACK");
            }
            catalog = wanted;
        }
        if (catalog.isEmpty()) {
            return new RecommendResponse("조건에 맞는 상품이 없습니다. 예산을 넓혀 보세요.", List.of(), "FALLBACK");
        }
        Set<String> existing = RoomLabelMapper.existingCategories(req.getDetectedLabels());

        RecommendResponse r = null;
        if (gemini.getApiKey() != null && !gemini.getApiKey().isBlank()) {
            try {
                r = askLlm(req, catalog, existing);
                if (r.getItems().isEmpty()) {
                    log.warn("AI 응답에 쓸 수 있는 상품 ID가 없어 규칙 기반으로 대체합니다");
                    r = null;
                }
            } catch (Exception e) {
                log.warn("AI 호출 실패, 규칙 기반으로 대체: {}", e.getMessage());
            }
        }
        if (r == null) r = fallback(req, catalog, existing);
        return merge(r, note, overBudget, req.getCount());
    }

    record OutOfBudget(String note, List<RecommendResponse.Item> items) {}

    /**
     * 예산 안에 없는 '필요한 가구'마다 안내 문장을 만들고, 같은 종류 중 예산에 가까운 상품을 perNeed개씩 고릅니다.
     * 예산을 넘는 상품은 싼 순서(예산과의 차이가 작은 순서)로 보여 줍니다.
     */
    private OutOfBudget outOfBudget(RecommendRequest req, List<String> missing, int perNeed) {
        long min = req.getBudgetMin() == null ? 0 : req.getBudgetMin();
        long max = (req.getBudgetMax() == null || req.getBudgetMax() <= 0) ? Long.MAX_VALUE : req.getBudgetMax();
        List<Product> all = loadCatalog(0, Long.MAX_VALUE);
        String range = budgetText(req);
        List<String> lines = new ArrayList<>();
        List<RecommendResponse.Item> items = new ArrayList<>();
        for (String need : missing) {
            List<Product> sameKind = all.stream()
                    .filter(p -> p.names().contains(need))
                    .sorted(Comparator.comparingLong((Product p) -> gap(p.price(), min, max)).thenComparingLong(Product::price))
                    .toList();
            if (sameKind.isEmpty()) {
                lines.add(String.format("'%s' 상품은 아직 판매하지 않습니다.", need));
                continue;
            }
            lines.add(String.format("%s %s 상품이 없어 예산에 가까운 %s 상품을 함께 보여 드립니다.", range, need, need));
            for (Product p : sameKind.stream().limit(perNeed).toList()) {
                String reason = p.price() > max
                        ? String.format("예산보다 %,d원 비싸지만 예산에 가장 가까운 %s 상품입니다.", p.price() - max, need)
                        : String.format("예산보다 %,d원 저렴한 %s 상품입니다.", min - p.price(), need);
                items.add(toItem(p, reason));
            }
        }
        return new OutOfBudget(String.join(" ", lines), items);
    }

    private static long gap(long price, long min, long max) {
        if (price > max) return price - max;
        if (price < min) return min - price;
        return 0;
    }

    /** 예산 안의 추천 뒤에 예산 밖 상품을 붙이고, 전체를 요청 개수로 자릅니다. 예산 밖 상품은 종류마다 최소 1개는 남깁니다. */
    private static RecommendResponse merge(RecommendResponse r, String note, List<RecommendResponse.Item> overBudget, int count) {
        List<RecommendResponse.Item> items = new ArrayList<>(r.getItems());
        if (!overBudget.isEmpty()) {
            int keepInBudget = Math.max(0, count - overBudget.size());
            items = new ArrayList<>(items.subList(0, Math.min(items.size(), keepInBudget)));
            for (RecommendResponse.Item o : overBudget) {
                if (items.size() >= count) break;
                if (items.stream().noneMatch(i -> i.getProductId().equals(o.getProductId()))) items.add(o);
            }
        }
        String summary = note == null || note.isEmpty() ? r.getSummary()
                : (r.getSummary() == null || r.getSummary().isBlank() ? note : note + " " + r.getSummary());
        return new RecommendResponse(summary, items, r.getSource());
    }

    private static String budgetText(RecommendRequest req) {
        long min = req.getBudgetMin() == null ? 0 : req.getBudgetMin();
        long max = req.getBudgetMax() == null ? 0 : req.getBudgetMax();
        if (min > 0 && max > 0) return String.format("예산 %,d원~%,d원 범위에", min, max);
        if (max > 0) return String.format("예산 %,d원 이하의", max);
        if (min > 0) return String.format("예산 %,d원 이상의", min);
        return "판매 중인";
    }


    /** 카테고리는 대·중·소 3단계라서 부모를 두 번 조인해 이름을 모두 가져옵니다. 컬럼은 엔티티 기준(name). */
    private List<Product> loadCatalog(RecommendRequest req) {
        long min = req.getBudgetMin() == null ? 0 : req.getBudgetMin();
        long max = (req.getBudgetMax() == null || req.getBudgetMax() <= 0) ? Long.MAX_VALUE : req.getBudgetMax();
        return loadCatalog(min, max);
    }

    private List<Product> loadCatalog(long min, long max) {
        return jdbc.query("""
                SELECT p.product_id, p.name, c.name, p1.name, p2.name, p.description, p.price, p.image_url
                FROM product p
                JOIN category c ON p.category_id = c.category_id
                LEFT JOIN category p1 ON c.parent_id = p1.category_id
                LEFT JOIN category p2 ON p1.parent_id = p2.category_id
                WHERE p.price BETWEEN ? AND ?
                ORDER BY p.product_id
                """,
                (rs, i) -> {
                    String leaf = rs.getString(3), mid = rs.getString(4), top = rs.getString(5);
                    List<String> names = new ArrayList<>();
                    for (String n : new String[]{leaf, mid, top}) if (n != null) names.add(n);
                    String group = top != null ? mid : leaf;          // 소파, 책상, 스탠드 같은 한 단계 아래 분류
                    Collections.reverse(names);                        // 대 > 중 > 소 순서
                    return new Product(rs.getLong(1), rs.getString(2), group, names,
                            String.join(" > ", names), rs.getString(6), rs.getLong(7), rs.getString(8));
                },
                min, max);
    }

    /** base-url 에 openai 가 들어 있거나 provider=openai 이면 OpenAI 호환(chat/completions) 형식, 아니면 Gemini 형식 */
    private boolean useOpenAi() {
        String url = gemini.getBaseUrl() == null ? "" : gemini.getBaseUrl().toLowerCase(Locale.ROOT);
        return "openai".equalsIgnoreCase(gemini.getProvider()) || url.contains("openai");
    }

    private RecommendResponse askLlm(RecommendRequest req, List<Product> catalog, Set<String> existing) throws Exception {
        // 토큰을 아끼려고 설명 문장은 보내지 않습니다. 이름과 분류 경로, 가격만으로 충분합니다.
        String catalogText = catalog.stream()
                .map(p -> String.format("%d|%s|%s|%d", p.id(), p.path(), p.name(), p.price()))
                .collect(Collectors.joining("\n"));

        String prompt = """
                너는 이사 직후 1인 가구에게 가구를 추천하는 인테리어 도우미다.
                반드시 아래 [상품 목록]에 있는 상품 ID만 골라라. 목록에 없는 상품은 절대 만들지 마라.
                [사용자 조건]의 '필요한 가구'가 입력되어 있으면 그 가구에 해당하는 상품만 골라라. 다른 종류의 가구나 소품은 넣지 마라.
                '필요한 가구'가 미입력일 때만 방 종류와 스타일에 맞춰 자유롭게 구성해도 된다.
                같은 종류는 가능하면 고르게 나누고, 방에 이미 있는 가구 종류는 되도록 피하라.
                이유는 상품마다 한 문장(40자 이내)으로 쓰고, summary는 한 문장으로 써라.

                [사용자 조건]
                방 종류: %s
                방 크기: %s
                원하는 분위기: %s
                필요한 가구: %s
                사진에서 이미 보이는 가구: %s
                추천 개수: %d

                [상품 목록] (ID|분류|이름|가격(원))
                %s

                아래 JSON 형식으로만 답하라.
                {"summary": "전체 추천 설명", "items": [{"productId": 숫자, "reason": "이유"}]}
                """.formatted(
                nz(req.getRoomType()), nz(req.getRoomSize()), join(req.getStyleTags()),
                join(req.getFurnitureNeeds()), existing.isEmpty() ? "알 수 없음" : String.join(", ", existing),
                req.getCount(), catalogText);

        boolean openAi = useOpenAi();
        String content = openAi ? callOpenAi(prompt, req.getCount()) : callGemini(prompt);
        JsonNode result = om.readTree(stripFence(content));

        // 서버 검증: DB에 있는 상품 ID만 남기고, 중복 제거, 필요한 가구가 아니면 제거, 개수 제한
        Map<Long, Product> byId = catalog.stream().collect(Collectors.toMap(Product::id, p -> p));
        List<String> needs = req.getFurnitureNeeds() == null ? List.of() : req.getFurnitureNeeds();
        List<RecommendResponse.Item> items = new ArrayList<>();
        Set<Long> seen = new HashSet<>();
        for (JsonNode n : result.path("items")) {
            long id = n.path("productId").asLong(-1);
            Product p = byId.get(id);
            if (p == null || !seen.add(id)) continue;
            if (!needs.isEmpty() && !matches(p, needs)) continue;   // 필요한 가구가 아니면 버림
            items.add(toItem(p, n.path("reason").asText("")));
            if (items.size() >= req.getCount()) break;
        }
        return new RecommendResponse(result.path("summary").asText(""), items, openAi ? "OPENAI" : "GEMINI");
    }

    private String callGemini(String prompt) throws Exception {
        Map<String, Object> body = Map.of(
                "contents", List.of(Map.of("role", "user", "parts", List.of(Map.of("text", prompt)))),
                "generationConfig", Map.of("responseMimeType", "application/json", "temperature", 0.4));

        String raw = restClient.post()
                .uri(gemini.getBaseUrl() + "/models/{model}:generateContent", gemini.getModel())
                .header("x-goog-api-key", gemini.getApiKey())
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(String.class);

        JsonNode text = om.readTree(raw).at("/candidates/0/content/parts/0/text");
        if (text.isMissingNode()) throw new IllegalStateException("Gemini 응답에 text가 없습니다: " + raw);
        return text.asText();
    }

    /** OpenAI 호환 API (SSAFY GMS: .../gmsapi/api.openai.com/v1). 응답 길이 상한으로 토큰 사용량을 제한합니다. */
    private String callOpenAi(String prompt, int count) throws Exception {
        Map<String, Object> body = new LinkedHashMap<>();
        String model = gemini.getModel() == null ? "" : gemini.getModel();
        body.put("model", model);
        body.put("response_format", Map.of("type", "json_object"));
        if (isReasoningModel(model)) {
            // gpt-5 계열은 추론 모델이라 developer 역할을 쓰고, max_tokens 대신 max_completion_tokens 를 받으며
            // temperature 는 기본값만 허용합니다. 상한에는 추론에 쓰는 토큰도 포함되므로 넉넉하게 잡습니다.
            body.put("messages", List.of(
                    Map.of("role", "developer", "content", "You are an interior furniture recommender. Answer in Korean, with JSON only."),
                    Map.of("role", "user", "content", prompt)));
            body.put("reasoning_effort", "low");
            body.put("max_completion_tokens", 2000 + count * 200);
        } else {
            body.put("messages", List.of(
                    Map.of("role", "system", "content", "You are an interior furniture recommender. Answer with JSON only."),
                    Map.of("role", "user", "content", prompt)));
            body.put("temperature", 0.4);
            body.put("max_tokens", 250 + count * 150);
        }

        String raw = restClient.post()
                .uri(gemini.getBaseUrl() + "/chat/completions")
                .header("Authorization", "Bearer " + gemini.getApiKey())
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(String.class);

        JsonNode text = om.readTree(raw).at("/choices/0/message/content");
        if (text.isMissingNode()) throw new IllegalStateException("OpenAI 응답에 content가 없습니다: " + raw);
        return text.asText();
    }

    /** 키가 없거나 AI가 실패했을 때도 시연이 끊기지 않도록 하는 규칙 기반 추천 */
    private RecommendResponse fallback(RecommendRequest req, List<Product> catalog, Set<String> existing) {
        List<String> needs = req.getFurnitureNeeds() == null ? List.of() : req.getFurnitureNeeds();
        List<String> styles = req.getStyleTags() == null ? List.of() : req.getStyleTags();

        Comparator<Product> score = Comparator
                .comparingInt((Product p) -> matches(p, needs) ? 0 : 1)
                .thenComparingInt(p -> matches(p, existing) ? 1 : 0)
                .thenComparingInt(p -> -(int) styles.stream()
                        .filter(s -> (p.name() + " " + nz(p.description())).contains(s)).count())
                .thenComparingLong(Product::price);

        List<Product> sorted = catalog.stream().sorted(score).toList();
        if (!needs.isEmpty() && sorted.stream().anyMatch(p -> matches(p, needs))) {
            sorted = sorted.stream().filter(p -> matches(p, needs)).toList();   // 필요한 가구만
        }
        int cap = Math.max(2, (int) Math.ceil(req.getCount() / (double) Math.max(1, needs.size())));
        Map<String, Integer> perCategory = new HashMap<>();
        List<RecommendResponse.Item> items = new ArrayList<>();
        for (Product p : sorted) {
            if (perCategory.merge(p.category(), 1, Integer::sum) > cap) continue;
            String reason = matches(p, needs) ? "필요하다고 고른 " + p.category() + " 상품입니다."
                    : "예산 안에서 고른 " + p.category() + " 상품입니다.";
            items.add(toItem(p, reason));
            if (items.size() >= req.getCount()) break;
        }
        return new RecommendResponse("선택한 조건과 예산에 맞춰 고른 상품입니다.", items, "FALLBACK");
    }

    /** gpt-5 계열과 o 시리즈는 추론 모델 */
    private static boolean isReasoningModel(String model) {
        String m = model.toLowerCase(Locale.ROOT);
        return m.startsWith("gpt-5") || m.matches("^o\\d.*");
    }

    private static boolean matches(Product p, Collection<String> wanted) {
        return p.names().stream().anyMatch(wanted::contains);
    }

    private RecommendResponse.Item toItem(Product p, String reason) {
        return new RecommendResponse.Item(p.id(), p.name(), p.category(), p.price(), p.imageUrl(), reason);
    }

    private static String stripFence(String s) {
        String t = s.trim();
        if (t.startsWith("```")) t = t.replaceFirst("^```(json)?", "").replaceFirst("```$", "").trim();
        return t;
    }

    private static String nz(String s) { return s == null || s.isBlank() ? "미입력" : s; }

    private static String join(List<String> l) { return l == null || l.isEmpty() ? "미입력" : String.join(", ", l); }
}
