package com.assessment.orderapi.service;

import com.assessment.orderapi.api.dto.CreateOrderItemRequest;
import com.assessment.orderapi.api.dto.CreateOrderRequest;
import com.assessment.orderapi.api.dto.OrderItemResponse;
import com.assessment.orderapi.api.dto.OrderResponse;
import com.assessment.orderapi.domain.Order;
import com.assessment.orderapi.domain.OrderItem;
import com.assessment.orderapi.domain.OrderStatus;
import com.assessment.orderapi.exception.BadRequestException;
import com.assessment.orderapi.exception.ConflictException;
import com.assessment.orderapi.exception.NotFoundException;
import com.assessment.orderapi.repository.OrderRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Service
public class OrderServiceImpl implements OrderService {
    private static final Logger log = LoggerFactory.getLogger(OrderServiceImpl.class);

    private final OrderRepository orderRepository;

    public OrderServiceImpl(OrderRepository orderRepository) {
        this.orderRepository = orderRepository;
    }

    @Override
    public OrderResponse createOrder(CreateOrderRequest request) {
        List<OrderItem> items = request.items().stream()
                .map(this::toOrderItem)
                .toList();

        BigDecimal total = items.stream()
                .map(item -> item.unitPrice().multiply(BigDecimal.valueOf(item.quantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Order order = new Order(
                UUID.randomUUID(),
                request.customerId(),
                items,
                total,
                OrderStatus.CREATED
        );

        orderRepository.save(order);
        log.info("创建订单 {} 所属客户 {}", order.getOrderId(), order.getCustomerId());
        return toResponse(order);
    }

    /**
     * 此 checkout 方法包含了针对生产环境的改进和考量。
     *
     * 当前实现（权衡与假设）：
     * - 幂等性：当前的幂等性检查对于单实例部署是足够的。它依赖于存储在 Order 对象中的 `checkoutIdempotencyKey`。
     * - 并发控制：`synchronized (order)` 块确保了在单个 JVM 上的线程安全。根据评估的限制，这是一个保持解决方案简单且无外部依赖的有意选择。它之所以有效，是因为 `InMemoryOrderRepository` 对给定的 ID 始终返回相同的对象引用。
     *
     * 未来改进方向（如果时间充裕）：
     * 1. 分布式幂等性：在多实例、分布式环境下，当前方法是不够的。一个更稳健的解决方案应包含：
     *    a. 使用分布式缓存（如 Redis）来存储幂等键。
     *    b. 该键将映射到请求的处理状态（例如：处理中、已完成）以及最终的响应结果。
     *    c. 这可以防止跨不同节点的竞态条件，并允许安全的重试。
     *
     * 2. 分布式并发控制：如果我们切换到持久化数据库（例如使用 JPA 的 PostgreSQL），`synchronized` 块将失效，因为每次事务都会获取到一个不同的对象实例。为了处理这个问题，我会：
     *    a. 在 Order 实体上使用 `@Version` 注解来实现乐观锁。这通常很高效且适用于中低竞争场景。
     *    b. 对于高竞争场景，在数据库层面使用悲观锁（例如 `SELECT ... FOR UPDATE`）将是防止同一订单并发结算的更可靠选择。
     *
     * 3. 重构 Mapper：`toOrderItem` 和 `toResponse` 方法可以被提取到一个专门的 Mapper 类中，以改善关注点分离，使得服务层更加整洁，从而更专注于核心业务逻辑。
     */
    @Override
    public OrderResponse checkoutOrder(UUID orderId, String idempotencyKey) {
        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            throw new BadRequestException("Idempotency-Key 请求头是必填项");
        }

        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new NotFoundException("未找到订单 ID: " + orderId));

        // 单实例线程安全的同步块。关于分布式环境的考量，请参阅上方注释。
        synchronized (order) {
            if (order.getStatus() == OrderStatus.CHECKED_OUT) {
                // 如果幂等键匹配，则视为安全的重试，直接返回现有的响应。
                if (idempotencyKey.equals(order.getCheckoutIdempotencyKey())) {
                    log.warn("对于已结算的订单 {} 进行了幂等重试", orderId);
                    return toResponse(order);
                }
                // 如果键不一致，则存在冲突。
                throw new ConflictException("订单已使用不同的幂等键完成结算");
            }

            order.setStatus(OrderStatus.CHECKED_OUT);
            order.setCheckoutIdempotencyKey(idempotencyKey);
            orderRepository.save(order);
        }

        log.info("结算订单 {} 使用幂等键 {}", orderId, idempotencyKey);
        return toResponse(order);
    }



    @Override
    public OrderResponse getOrder(UUID orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new NotFoundException("未找到订单 ID: " + orderId));
        return toResponse(order);
    }

    /**
     * 在大型应用中，这些映射方法会被提取到一个专门的 Mapper 类中
     * 例如使用 MapStruct 以遵循单一职责原则，并使服务层更加清晰。
     **/
    private OrderItem toOrderItem(CreateOrderItemRequest dto) {
        return new OrderItem(dto.sku(), dto.quantity(), dto.unitPrice());
    }

    private OrderResponse toResponse(Order order) {
        List<OrderItemResponse> items = order.getItems().stream()
                .map(item -> new OrderItemResponse(item.sku(), item.quantity(), item.unitPrice()))
                .toList();

        return new OrderResponse(
                order.getOrderId(),
                order.getCustomerId(),
                items,
                order.getStatus(),
                order.getTotalAmount()
        );
    }
}
