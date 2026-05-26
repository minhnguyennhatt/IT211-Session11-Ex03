# Phần 1: Phân tích logic

## Kịch bản phức tạp

Giả sử hệ thống có sản phẩm:

```text
Sản phẩm X
Tồn kho ban đầu: 10
Giá hiện hành: 100.000 VND
```

Luồng xử lý:

```text
1. Người dùng A thêm sản phẩm X vào giỏ với số lượng 5.
2. Giỏ hàng của A hiện có 5 sản phẩm X.
3. Người dùng B mua 3 sản phẩm X.
4. Tồn kho thực tế của sản phẩm X giảm từ 10 xuống còn 7.
5. Người dùng A cập nhật số lượng sản phẩm X trong giỏ từ 5 lên 8.
```

Lúc này hệ thống phải kiểm tra lại tồn kho mới nhất. Nếu tồn kho hiện tại chỉ còn `7`, thì người dùng A **không được phép cập nhật lên 8**.

---

## Các điểm dễ gây lỗi

### 1. Không kiểm tra tồn kho hiện hành

Nếu `ShoppingCartService` chỉ kiểm tra tồn kho lúc thêm vào giỏ mà không kiểm tra lại khi cập nhật, hệ thống có thể cho phép người dùng đặt quá số lượng tồn kho.

Ví dụ:

```text
Tồn kho hiện tại: 7
Người dùng cập nhật giỏ lên: 8
```

Kết quả sai:

```text
Giỏ hàng được cập nhật thành 8 sản phẩm
```

Kết quả đúng:

```text
Ném lỗi: Not enough stock
```

---

### 2. Cho phép số lượng <= 0

Theo quy tắc nghiệp vụ, số lượng sản phẩm trong giỏ phải luôn lớn hơn `0`.

Các giá trị lỗi:

```text
quantity = 0
quantity = -1
quantity = -5
```

Nếu không kiểm tra chặt, giỏ hàng có thể bị sai dữ liệu hoặc tổng tiền bị âm.

---

### 3. Không lấy giá hiện hành của sản phẩm

Giá trong giỏ phải dựa trên giá hiện tại của sản phẩm.

Ví dụ:

```text
Lúc thêm vào giỏ: 100.000 VND
Sau đó giá đổi thành: 120.000 VND
```

Khi tính tổng tiền, hệ thống phải dùng:

```text
120.000 VND
```

Không được dùng giá cũ `100.000 VND`.

---

### 4. Sản phẩm đã bị xóa khỏi hệ thống nhưng vẫn còn trong giỏ

Một sản phẩm có thể đã bị xóa khỏi hệ thống nhưng vẫn tồn tại trong giỏ hàng cũ của người dùng.

Nếu người dùng xóa sản phẩm đó khỏi giỏ, hệ thống nên cho phép xóa dựa trên `productId` trong giỏ, không nên bắt buộc sản phẩm phải còn tồn tại trong `ProductRepository`.

Hành vi đúng:

```text
Sản phẩm đã bị xóa khỏi hệ thống
Nhưng vẫn còn trong giỏ
Người dùng xóa khỏi giỏ
Hệ thống xóa thành công
```

---

### 5. Giỏ hàng chưa tồn tại

Khi người dùng thêm sản phẩm lần đầu, có thể chưa có giỏ hàng trong database.

Hệ thống phải tự tạo giỏ hàng mới.

Hành vi đúng:

```text
Không tìm thấy cart của user
Tạo cart mới
Thêm item vào cart
Lưu cart vào database
```

---