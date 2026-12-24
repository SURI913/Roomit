package com.ssafy.roomit.service;

import com.ssafy.roomit.dto.request.OrderRequest;
import com.ssafy.roomit.dto.response.OrderListResponse;
import com.ssafy.roomit.dto.response.OrderResponse;
import com.ssafy.roomit.entity.*;
import com.ssafy.roomit.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.NoSuchElementException;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class OrderService {

    private static final int MAX_MONTHS = 60;

    private final OrderRepository orderRepository;
    private final CartRepository cartRepository;
    private final StoreRepository storeRepository;
    private final UserRepository userRepository;
    private final InventoryService inventoryService;

    @Transactional
    public OrderResponse createOrder(Long userId, OrderRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new NoSuchElementException("사용자를 찾을 수 없습니다"));

        Cart cart = cartRepository.findByUserUserId(userId)
                .orElseThrow(() -> new IllegalArgumentException("장바구니가 비어있습니다"));

        if (cart.getItems().isEmpty()) {
            throw new IllegalArgumentException("장바구니가 비어있습니다");
        }

        Store pickupStore = null;
        if (request.getPickupStoreId() != null) {
            pickupStore = storeRepository.findById(request.getPickupStoreId())
                    .orElseThrow(() -> new NoSuchElementException("매장을 찾을 수 없습니다"));
        }

        // 픽업 매장을 고르면 매장 픽업, 아니면 배송
        FulfillmentChoice fulfillmentChoice =
                pickupStore != null ? FulfillmentChoice.PICKUP : FulfillmentChoice.DELIVERY;

        CustomerOrder order = CustomerOrder.builder()
                .user(user)
                .fulfillmentChoice(fulfillmentChoice)
                .deliveryAddress(request.getDeliveryAddress())
                .deliveryZipcode(request.getDeliveryZipcode())
                .deliveryPhone(request.getDeliveryPhone())
                .pickupStore(pickupStore)
                .build();

        long totalAmount = 0L;

        for (CartItem cartItem : cart.getItems()) {
            OrderItem orderItem = OrderItem.builder()
                    .order(order)
                    .product(cartItem.getProduct())
                    .quantity(cartItem.getQuantity())
                    .unitPrice(cartItem.getProduct().getPrice())
                    .build();
            order.getOrderItems().add(orderItem);

            totalAmount += cartItem.getProduct().getPrice() * cartItem.getQuantity();
        }

        order.setTotalAmount(totalAmount);
        CustomerOrder saved = orderRepository.save(order);

        // 픽업 주문이면 그 매장 재고를 줄입니다. 배송은 출고 매장이 정해져 있지 않아 줄이지 않습니다.
        // 동시 주문끼리 서로 기다리다 멈추지 않도록 항상 상품 ID 순서로 잠급니다.
        if (pickupStore != null) {
            Long storeId = pickupStore.getStoreId();
            saved.getOrderItems().stream()
                    .sorted(Comparator.comparing((OrderItem i) -> i.getProduct().getProductId()))
                    .forEach(i -> inventoryService.decreaseForPickup(storeId, i.getProduct().getProductId(), i.getQuantity()));
        }

        // 주문 완료 후 장바구니 비우기
        cart.getItems().clear();
        cartRepository.save(cart);

        return OrderResponse.from(saved);
    }

    /** 최근 months개월 동안의 주문. 시작일은 0시부터 포함합니다. (예: 12/23에 3개월이면 9/23 00:00부터) */
    public List<OrderListResponse> getOrders(Long userId, int months) {
        if (months < 1 || months > MAX_MONTHS) {
            throw new IllegalArgumentException("조회 기간은 1~" + MAX_MONTHS + "개월이어야 합니다");
        }
        LocalDateTime from = LocalDate.now().minusMonths(months).atStartOfDay();
        return orderRepository.findByUserUserIdAndOrderedAtGreaterThanEqualOrderByOrderedAtDesc(userId, from).stream()
                .map(OrderListResponse::from)
                .toList();
    }

    public OrderResponse getOrderById(Long userId, Long orderId) {
        CustomerOrder order = orderRepository.findById(orderId)
                .filter(o -> o.getUser().getUserId().equals(userId))
                .orElseThrow(() -> new NoSuchElementException("주문을 찾을 수 없습니다"));
        return OrderResponse.from(order);
    }
}
