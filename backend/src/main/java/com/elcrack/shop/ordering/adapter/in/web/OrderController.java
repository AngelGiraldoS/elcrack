package com.elcrack.shop.ordering.adapter.in.web;

import com.elcrack.shop.ordering.application.port.in.OrderHistoryUseCase;
import com.elcrack.shop.ordering.application.port.in.PlaceOrderUseCase;
import com.elcrack.shop.ordering.domain.Order;
import com.elcrack.shop.ordering.domain.ShippingAddress;
import com.elcrack.shop.shared.adapter.web.PageResponse;
import com.elcrack.shop.shared.domain.PageQuery;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.net.URI;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Pedidos")
@RestController
@RequestMapping("/api/v1/orders")
class OrderController {

    // Sin campo de precio: el servidor siempre lo toma del catálogo.
    record ItemRequest(@NotNull UUID productId, @Min(1) @Max(99) int quantity) {
    }

    record AddressDto(@NotBlank @Size(max = 100) String recipient, @NotBlank @Size(max = 200) String street,
                      @NotBlank @Size(max = 100) String city,
                      @NotBlank @Pattern(regexp = "[A-Za-z0-9 -]{3,10}") String postalCode,
                      @NotBlank @Pattern(regexp = "[A-Z]{2}") String country) {
        ShippingAddress toDomain() {
            return new ShippingAddress(recipient.strip(), street.strip(), city.strip(), postalCode.strip(), country);
        }

        static AddressDto from(ShippingAddress a) {
            return new AddressDto(a.recipient(), a.street(), a.city(), a.postalCode(), a.country());
        }
    }

    record OrderRequest(@NotEmpty @Size(max = 50) List<@Valid @NotNull ItemRequest> items,
                        @NotNull @Valid AddressDto shippingAddress) {
        Map<UUID, Integer> quantities() {
            return items.stream().collect(
                    Collectors.toMap(ItemRequest::productId, ItemRequest::quantity, Integer::sum));
        }
    }

    record LineResponse(UUID productId, String productName, BigDecimal unitPrice, int quantity,
                        BigDecimal subtotal) {
    }

    record OrderResponse(UUID id, Instant createdAt, BigDecimal total, List<LineResponse> items,
                         AddressDto shippingAddress) {
        static OrderResponse from(Order order) {
            return new OrderResponse(order.id(), order.createdAt(), order.total().amount(),
                    order.lines().stream().map(l -> new LineResponse(l.productId(), l.productName(),
                            l.unitPrice().amount(), l.quantity(), l.subtotal().amount())).toList(),
                    AddressDto.from(order.address()));
        }
    }

    private final PlaceOrderUseCase placeOrder;
    private final OrderHistoryUseCase orders;

    OrderController(PlaceOrderUseCase placeOrder, OrderHistoryUseCase orders) {
        this.placeOrder = placeOrder;
        this.orders = orders;
    }

    @Operation(summary = "Crea un pedido",
            description = "Repetir la misma Idempotency-Key devuelve el pedido original (200) sin duplicarlo")
    @PostMapping
    ResponseEntity<OrderResponse> place(@AuthenticationPrincipal Jwt jwt,
                                        @RequestHeader("Idempotency-Key") UUID idempotencyKey,
                                        @Valid @RequestBody OrderRequest request) {
        PlaceOrderUseCase.Result result = placeOrder.place(new PlaceOrderUseCase.Command(
                userId(jwt), idempotencyKey, request.quantities(), request.shippingAddress().toDomain()));
        OrderResponse body = OrderResponse.from(result.order());
        return result.created()
                ? ResponseEntity.created(URI.create("/api/v1/orders/" + body.id())).body(body)
                : ResponseEntity.ok(body);
    }

    @Operation(summary = "Historial de pedidos del usuario autenticado")
    @GetMapping
    PageResponse<OrderResponse> history(@AuthenticationPrincipal Jwt jwt,
                                        @RequestParam(defaultValue = "0") int page,
                                        @RequestParam(defaultValue = "10") int size) {
        return PageResponse.from(orders.history(userId(jwt), new PageQuery(page, size)).map(OrderResponse::from));
    }

    @Operation(summary = "Detalle de un pedido propio")
    @GetMapping("/{id}")
    OrderResponse get(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return OrderResponse.from(orders.get(userId(jwt), id));
    }

    private static UUID userId(Jwt jwt) {
        return UUID.fromString(jwt.getSubject());
    }
}
