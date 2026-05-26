package com.session11ex03;

import java.util.Optional;

public class ShoppingCartService {

    private final ProductRepository productRepository;
    private final CartRepository cartRepository;

    public ShoppingCartService(ProductRepository productRepository, CartRepository cartRepository) {
        this.productRepository = productRepository;
        this.cartRepository = cartRepository;
    }

    public ShoppingCart addProductToCart(String userId, String productId, int quantity) {
        validateQuantity(quantity);

        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new IllegalArgumentException("Product not found with ID: " + productId));

        if (quantity > product.getStockQuantity()) {
            throw new IllegalArgumentException("Not enough stock for product ID: " + productId);
        }

        ShoppingCart cart = cartRepository.findByUserId(userId)
                .orElseGet(() -> new ShoppingCart(userId));

        Optional<CartItem> existingItemOpt = cart.getItems()
                .stream()
                .filter(item -> item.getProductId().equals(productId))
                .findFirst();

        if (existingItemOpt.isPresent()) {
            CartItem existingItem = existingItemOpt.get();
            int newQuantity = existingItem.getQuantity() + quantity;

            if (newQuantity > product.getStockQuantity()) {
                throw new IllegalArgumentException("Not enough stock for product ID: " + productId);
            }

            existingItem.setQuantity(newQuantity);
            existingItem.setUnitPrice(product.getPrice());
        } else {
            CartItem newItem = new CartItem(productId, quantity, product.getPrice());
            cart.getItems().add(newItem);
        }

        return cartRepository.save(cart);
    }

    public ShoppingCart updateProductQuantity(String userId, String productId, int newQuantity) {
        validateQuantity(newQuantity);

        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new IllegalArgumentException("Product not found with ID: " + productId));

        if (newQuantity > product.getStockQuantity()) {
            throw new IllegalArgumentException("Not enough stock for product ID: " + productId);
        }

        ShoppingCart cart = cartRepository.findByUserId(userId)
                .orElseThrow(() -> new IllegalArgumentException("Cart not found for user ID: " + userId));

        CartItem item = cart.getItems()
                .stream()
                .filter(cartItem -> cartItem.getProductId().equals(productId))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Product not found in cart with ID: " + productId));

        item.setQuantity(newQuantity);
        item.setUnitPrice(product.getPrice());

        return cartRepository.save(cart);
    }

    public ShoppingCart removeProductFromCart(String userId, String productId) {
        ShoppingCart cart = cartRepository.findByUserId(userId)
                .orElseThrow(() -> new IllegalArgumentException("Cart not found for user ID: " + userId));

        boolean removed = cart.getItems()
                .removeIf(item -> item.getProductId().equals(productId));

        if (!removed) {
            throw new IllegalArgumentException("Product not found in cart with ID: " + productId);
        }

        return cartRepository.save(cart);
    }

    private void validateQuantity(int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be positive");
        }
    }
}
