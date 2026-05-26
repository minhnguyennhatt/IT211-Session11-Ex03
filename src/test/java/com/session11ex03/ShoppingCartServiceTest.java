package com.session11ex03;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ShoppingCartServiceTest {

    @Mock
    private ProductRepository productRepository;

    @Mock
    private CartRepository cartRepository;

    private ShoppingCartService shoppingCartService;

    @BeforeEach
    void setUp() {
        shoppingCartService = new ShoppingCartService(productRepository, cartRepository);
    }

    @Test
    @DisplayName("Happy Path - Thêm sản phẩm vào giỏ hàng đã tồn tại")
    void addProductToCart_WhenCartExistsAndProductValid_ShouldAddProduct() {
        String userId = "U001";
        String productId = "P001";

        Product product = new Product(productId, "Laptop", 10, BigDecimal.valueOf(1000));
        ShoppingCart cart = new ShoppingCart(userId);

        when(productRepository.findById(productId)).thenReturn(Optional.of(product));
        when(cartRepository.findByUserId(userId)).thenReturn(Optional.of(cart));
        when(cartRepository.save(any(ShoppingCart.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ShoppingCart result = shoppingCartService.addProductToCart(userId, productId, 2);

        assertThat(result.getItems()).hasSize(1);
        assertThat(result.getItems().get(0).getProductId()).isEqualTo(productId);
        assertThat(result.getItems().get(0).getQuantity()).isEqualTo(2);
        assertThat(result.getItems().get(0).getUnitPrice()).isEqualByComparingTo(BigDecimal.valueOf(1000));
        assertThat(result.getTotalAmount()).isEqualByComparingTo(BigDecimal.valueOf(2000));

        verify(productRepository).findById(productId);
        verify(cartRepository).findByUserId(userId);
        verify(cartRepository).save(cart);
    }

    @Test
    @DisplayName("Happy Path - Thêm sản phẩm vào giỏ hàng chưa tồn tại thì tự tạo giỏ mới")
    void addProductToCart_WhenCartDoesNotExist_ShouldCreateNewCart() {
        String userId = "U002";
        String productId = "P002";

        Product product = new Product(productId, "Mouse", 20, BigDecimal.valueOf(100));

        when(productRepository.findById(productId)).thenReturn(Optional.of(product));
        when(cartRepository.findByUserId(userId)).thenReturn(Optional.empty());
        when(cartRepository.save(any(ShoppingCart.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ArgumentCaptor<ShoppingCart> cartCaptor = ArgumentCaptor.forClass(ShoppingCart.class);

        ShoppingCart result = shoppingCartService.addProductToCart(userId, productId, 3);

        verify(cartRepository).save(cartCaptor.capture());

        ShoppingCart savedCart = cartCaptor.getValue();

        assertThat(result.getUserId()).isEqualTo(userId);
        assertThat(savedCart.getUserId()).isEqualTo(userId);
        assertThat(savedCart.getItems()).hasSize(1);
        assertThat(savedCart.getItems().get(0).getProductId()).isEqualTo(productId);
        assertThat(savedCart.getItems().get(0).getQuantity()).isEqualTo(3);
        assertThat(savedCart.getTotalAmount()).isEqualByComparingTo(BigDecimal.valueOf(300));
    }

    @Test
    @DisplayName("Happy Path - Thêm sản phẩm đã có trong giỏ thì tăng số lượng")
    void addProductToCart_WhenProductAlreadyInCart_ShouldIncreaseQuantity() {
        String userId = "U003";
        String productId = "P003";

        Product product = new Product(productId, "Keyboard", 10, BigDecimal.valueOf(200));
        ShoppingCart cart = new ShoppingCart(userId);
        cart.getItems().add(new CartItem(productId, 2, BigDecimal.valueOf(200)));

        when(productRepository.findById(productId)).thenReturn(Optional.of(product));
        when(cartRepository.findByUserId(userId)).thenReturn(Optional.of(cart));
        when(cartRepository.save(any(ShoppingCart.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ShoppingCart result = shoppingCartService.addProductToCart(userId, productId, 3);

        assertThat(result.getItems()).hasSize(1);
        assertThat(result.getItems().get(0).getQuantity()).isEqualTo(5);
        assertThat(result.getTotalAmount()).isEqualByComparingTo(BigDecimal.valueOf(1000));

        verify(cartRepository).save(cart);
    }

    @Test
    @DisplayName("Unhappy Path - Không cho thêm sản phẩm với số lượng <= 0")
    void addProductToCart_WhenQuantityIsInvalid_ShouldThrowException() {
        String userId = "U004";
        String productId = "P004";

        assertThatThrownBy(() -> shoppingCartService.addProductToCart(userId, productId, 0))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Quantity must be positive");

        verify(productRepository, never()).findById(anyString());
        verify(cartRepository, never()).findByUserId(anyString());
        verify(cartRepository, never()).save(any(ShoppingCart.class));
    }

    @Test
    @DisplayName("Unhappy Path - Không cho thêm sản phẩm vượt quá tồn kho")
    void addProductToCart_WhenQuantityGreaterThanStock_ShouldThrowException() {
        String userId = "U005";
        String productId = "P005";

        Product product = new Product(productId, "Monitor", 5, BigDecimal.valueOf(500));

        when(productRepository.findById(productId)).thenReturn(Optional.of(product));

        assertThatThrownBy(() -> shoppingCartService.addProductToCart(userId, productId, 8))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Not enough stock for product ID: P005");

        verify(productRepository).findById(productId);
        verify(cartRepository, never()).save(any(ShoppingCart.class));
    }

    @Test
    @DisplayName("Unhappy Path - Không cho thêm sản phẩm không tồn tại")
    void addProductToCart_WhenProductNotFound_ShouldThrowException() {
        String userId = "U006";
        String productId = "P999";

        when(productRepository.findById(productId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> shoppingCartService.addProductToCart(userId, productId, 1))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Product not found with ID: P999");

        verify(productRepository).findById(productId);
        verify(cartRepository, never()).findByUserId(anyString());
        verify(cartRepository, never()).save(any(ShoppingCart.class));
    }

    @Test
    @DisplayName("Happy Path - Cập nhật số lượng sản phẩm trong giỏ thành công")
    void updateProductQuantity_WhenValid_ShouldUpdateQuantity() {
        String userId = "U007";
        String productId = "P007";

        Product product = new Product(productId, "Phone", 10, BigDecimal.valueOf(800));
        ShoppingCart cart = new ShoppingCart(userId);
        cart.getItems().add(new CartItem(productId, 2, BigDecimal.valueOf(750)));

        when(productRepository.findById(productId)).thenReturn(Optional.of(product));
        when(cartRepository.findByUserId(userId)).thenReturn(Optional.of(cart));
        when(cartRepository.save(any(ShoppingCart.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ShoppingCart result = shoppingCartService.updateProductQuantity(userId, productId, 4);

        assertThat(result.getItems()).hasSize(1);
        assertThat(result.getItems().get(0).getQuantity()).isEqualTo(4);

        // Giá phải được cập nhật theo giá hiện hành của Product
        assertThat(result.getItems().get(0).getUnitPrice()).isEqualByComparingTo(BigDecimal.valueOf(800));
        assertThat(result.getTotalAmount()).isEqualByComparingTo(BigDecimal.valueOf(3200));

        verify(productRepository).findById(productId);
        verify(cartRepository).findByUserId(userId);
        verify(cartRepository).save(cart);
    }

    @Test
    @DisplayName("Unhappy Path - Cập nhật số lượng vượt quá tồn kho mới sau khi người khác đã mua")
    void updateProductQuantity_WhenStockReducedByAnotherUser_ShouldThrowException() {
        String userId = "U008";
        String productId = "P008";

        // Người dùng A đang có 5 sản phẩm trong giỏ
        ShoppingCart cart = new ShoppingCart(userId);
        cart.getItems().add(new CartItem(productId, 5, BigDecimal.valueOf(100)));

        // Sau đó người dùng B mua bớt hàng, tồn kho hiện tại chỉ còn 7
        Product productAfterStockReduced = new Product(productId, "Headphone", 7, BigDecimal.valueOf(100));

        when(productRepository.findById(productId)).thenReturn(Optional.of(productAfterStockReduced));
        when(cartRepository.findByUserId(userId)).thenReturn(Optional.of(cart));

        // Người dùng A muốn cập nhật lên 8, vượt quá tồn kho hiện tại là 7
        assertThatThrownBy(() -> shoppingCartService.updateProductQuantity(userId, productId, 8))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Not enough stock for product ID: P008");

        assertThat(cart.getItems().get(0).getQuantity()).isEqualTo(5);

        verify(productRepository).findById(productId);
        verify(cartRepository, never()).save(any(ShoppingCart.class));
    }

    @Test
    @DisplayName("Unhappy Path - Không cho cập nhật số lượng <= 0")
    void updateProductQuantity_WhenQuantityIsInvalid_ShouldThrowException() {
        String userId = "U009";
        String productId = "P009";

        assertThatThrownBy(() -> shoppingCartService.updateProductQuantity(userId, productId, -1))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Quantity must be positive");

        verify(productRepository, never()).findById(anyString());
        verify(cartRepository, never()).findByUserId(anyString());
        verify(cartRepository, never()).save(any(ShoppingCart.class));
    }

    @Test
    @DisplayName("Unhappy Path - Không cho cập nhật sản phẩm không có trong giỏ")
    void updateProductQuantity_WhenProductNotInCart_ShouldThrowException() {
        String userId = "U010";
        String productId = "P010";

        Product product = new Product(productId, "Tablet", 10, BigDecimal.valueOf(600));
        ShoppingCart cart = new ShoppingCart(userId);

        when(productRepository.findById(productId)).thenReturn(Optional.of(product));
        when(cartRepository.findByUserId(userId)).thenReturn(Optional.of(cart));

        assertThatThrownBy(() -> shoppingCartService.updateProductQuantity(userId, productId, 2))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Product not found in cart with ID: P010");

        verify(cartRepository, never()).save(any(ShoppingCart.class));
    }

    @Test
    @DisplayName("Happy Path - Xóa sản phẩm khỏi giỏ hàng thành công")
    void removeProductFromCart_WhenProductExistsInCart_ShouldRemoveProduct() {
        String userId = "U011";
        String productId = "P011";

        ShoppingCart cart = new ShoppingCart(userId);
        cart.getItems().add(new CartItem(productId, 2, BigDecimal.valueOf(100)));
        cart.getItems().add(new CartItem("P012", 1, BigDecimal.valueOf(200)));

        when(cartRepository.findByUserId(userId)).thenReturn(Optional.of(cart));
        when(cartRepository.save(any(ShoppingCart.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ArgumentCaptor<ShoppingCart> cartCaptor = ArgumentCaptor.forClass(ShoppingCart.class);

        ShoppingCart result = shoppingCartService.removeProductFromCart(userId, productId);

        verify(cartRepository).save(cartCaptor.capture());

        ShoppingCart savedCart = cartCaptor.getValue();

        assertThat(result.getItems()).hasSize(1);
        assertThat(savedCart.getItems()).hasSize(1);
        assertThat(savedCart.getItems().get(0).getProductId()).isEqualTo("P012");
        assertThat(savedCart.getTotalAmount()).isEqualByComparingTo(BigDecimal.valueOf(200));

        verify(cartRepository).findByUserId(userId);
    }

    @Test
    @DisplayName("Happy Path - Xóa sản phẩm khỏi giỏ dù sản phẩm đã bị xóa khỏi hệ thống")
    void removeProductFromCart_WhenProductDeletedFromSystemButExistsInCart_ShouldRemoveSuccessfully() {
        String userId = "U012";
        String productId = "P013";

        ShoppingCart cart = new ShoppingCart(userId);
        cart.getItems().add(new CartItem(productId, 1, BigDecimal.valueOf(150)));

        when(cartRepository.findByUserId(userId)).thenReturn(Optional.of(cart));
        when(cartRepository.save(any(ShoppingCart.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ShoppingCart result = shoppingCartService.removeProductFromCart(userId, productId);

        assertThat(result.getItems()).isEmpty();
        assertThat(result.getTotalAmount()).isEqualByComparingTo(BigDecimal.ZERO);

        // Xóa khỏi giỏ không cần kiểm tra ProductRepository
        verify(productRepository, never()).findById(anyString());
        verify(cartRepository).save(cart);
    }

    @Test
    @DisplayName("Unhappy Path - Không cho xóa sản phẩm không tồn tại trong giỏ")
    void removeProductFromCart_WhenProductNotInCart_ShouldThrowException() {
        String userId = "U013";
        String productId = "P014";

        ShoppingCart cart = new ShoppingCart(userId);
        cart.getItems().add(new CartItem("P015", 1, BigDecimal.valueOf(300)));

        when(cartRepository.findByUserId(userId)).thenReturn(Optional.of(cart));

        assertThatThrownBy(() -> shoppingCartService.removeProductFromCart(userId, productId))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Product not found in cart with ID: P014");

        verify(cartRepository).findByUserId(userId);
        verify(cartRepository, never()).save(any(ShoppingCart.class));
    }
}
