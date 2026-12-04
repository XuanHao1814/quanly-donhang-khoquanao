package com.example.quanlydonhang.api;

import java.util.List;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.PATCH;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Path;
import retrofit2.http.Query;

public interface ApiService {

    @GET("api/health")
    Call<HealthResponse> health();

    @POST("api/auth/login")
    Call<TokenResponse> login(@Body LoginRequest request);

    @POST("api/auth/refresh")
    Call<TokenResponse> refresh(@Body RefreshRequest request);

    @POST("api/auth/logout")
    Call<Void> logout(@Body RefreshRequest request);

    @GET("api/auth/me")
    Call<UserInfo> me();

    /** keyword = null thi khong gui tham so, lay toan bo (toi da 200). */
    @GET("api/customers")
    Call<List<CustomerResponse>> customers(@Query("keyword") String keyword);

    @GET("api/customers/{id}")
    Call<CustomerResponse> customer(@Path("id") long id);

    @POST("api/customers")
    Call<CustomerResponse> createCustomer(@Body CustomerRequest request);

    @PUT("api/customers/{id}")
    Call<CustomerResponse> updateCustomer(@Path("id") long id, @Body CustomerRequest request);

    /** Chi OWNER duoc goi. May chu tra result = DELETED hoac MARKED_DELETED. */
    @DELETE("api/customers/{id}")
    Call<CustomerDeleteResponse> deleteCustomer(@Path("id") long id);
    /** Cac tham so null khong duoc gui. */
    @GET("api/categories")
    Call<List<CategoryResponse>> categories(@Query("keyword") String keyword,
                                            @Query("active") Boolean active);
    @POST("api/categories")
    Call<CategoryResponse> createCategory(@Body CategoryRequest request);

    @PUT("api/categories/{id}")
    Call<CategoryResponse> updateCategory(@Path("id") long id, @Body CategoryRequest request);

    @PATCH("api/categories/{id}/status")
    Call<CategoryResponse> setCategoryStatus(@Path("id") long id, @Body StatusRequest request);

    /** Chi OWNER duoc goi. Chi xoa duoc danh muc khong con san pham. */
    @DELETE("api/categories/{id}")
    Call<DeleteResponse> deleteCategory(@Path("id") long id);

    @GET("api/products")
    Call<List<ProductResponse>> products(@Query("keyword") String keyword,
                                         @Query("categoryId") Long categoryId,
                                         @Query("active") Boolean active);

    @GET("api/products/{id}")
    Call<ProductResponse> product(@Path("id") long id);

    @GET("api/variants")
    Call<List<VariantResponse>> variants(@Query("keyword") String keyword,
                                         @Query("productId") Long productId,
                                         @Query("active") Boolean active,
                                         @Query("lowStock") Boolean lowStock);

    @POST("api/products")
    Call<ProductResponse> createProduct(@Body ProductRequest request);

    @PUT("api/products/{id}")
    Call<ProductResponse> updateProduct(@Path("id") long id, @Body ProductRequest request);

    @PATCH("api/products/{id}/status")
    Call<ProductResponse> setProductStatus(@Path("id") long id, @Body StatusRequest request);

    @POST("api/variants")
    Call<VariantResponse> createVariant(@Body VariantCreateRequest request);

    @PUT("api/variants/{id}")
    Call<VariantResponse> updateVariant(@Path("id") long id, @Body VariantUpdateRequest request);

    @PATCH("api/variants/{id}/status")
    Call<VariantResponse> setVariantStatus(@Path("id") long id, @Body StatusRequest request);
    /** Chi OWNER duoc goi. Chi xoa duoc bien the chua tung co lich su kho hoac don hang. */
    @DELETE("api/variants/{id}")
    Call<DeleteResponse> deleteVariant(@Path("id") long id);
    @DELETE("api/products/{id}")
    Call<DeleteResponse> deleteProduct(@Path("id") long id);
    /** Cac tham so null khong duoc gui (may chu hieu la khong loc). */
    @GET("api/stock/levels")
    Call<List<StockLevelResponse>> stockLevels(@Query("keyword") String keyword,
                                               @Query("productId") String productId,
                                               @Query("status") String status,
                                               @Query("lowStockOnly") String lowStockOnly);

    @POST("api/stock/import")
    Call<MovementResponse> importStock(@Body StockImportRequest request);

    /** OWNER va STAFF deu goi duoc. newQuantity la ton kho thuc te sau khi kiem. */
    @POST("api/stock/adjust")
    Call<MovementResponse> adjustStock(@Body StockAdjustRequest request);

    /**
     * Chi OWNER duoc goi. Moi nhat truoc. from, to dang yyyy-MM-dd (tinh ca ngay to).
     * type: IMPORT, EXPORT_MANUAL, ADJUSTMENT, EXPORT_ORDER hoac RETURN_ORDER. limit toi da 200.
     * Cac tham so null khong duoc gui.
     */
    @GET("api/stock/movements")
    Call<List<MovementResponse>> stockMovements(@Query("variantId") String variantId,
                                                @Query("type") String type,
                                                @Query("from") String from,
                                                @Query("to") String to,
                                                @Query("limit") String limit);

    /** Cac tham so null khong duoc gui. */
    @GET("api/orders")
    Call<List<OrderSummaryResponse>> orders(@Query("keyword") String keyword,
                                            @Query("status") String status,
                                            @Query("customerId") String customerId,
                                            @Query("from") String from,
                                            @Query("to") String to,
                                            @Query("limit") String limit);

    @GET("api/orders/{id}")
    Call<OrderResponse> order(@Path("id") long id);

    @POST("api/orders/{id}/confirm")
    Call<OrderResponse> confirmOrder(@Path("id") long id, @Body OrderActionRequest request);

    @POST("api/orders/{id}/ship")
    Call<OrderResponse> shipOrder(@Path("id") long id, @Body OrderActionRequest request);

    @POST("api/orders/{id}/complete")
    Call<OrderResponse> completeOrder(@Path("id") long id, @Body OrderActionRequest request);

    @POST("api/orders/{id}/cancel")
    Call<OrderResponse> cancelOrder(@Path("id") long id, @Body OrderCancelRequest request);

    @POST("api/orders")
    Call<OrderResponse> createOrder(@Body OrderCreateRequest request);

    /** Se dung o buoc A4 (sua don nhap). */
    @PUT("api/orders/{id}")
    Call<OrderResponse> updateOrder(@Path("id") long id, @Body OrderCreateRequest request);

    /** Chi OWNER duoc goi. from va to dang yyyy-MM-dd, null thi khong loc. */
    @GET("api/reports/overview")
    Call<OverviewResponse> reportOverview(@Query("from") String from,
                                          @Query("to") String to);

    /** Chi OWNER duoc goi. limit la so (chuoi), null thi may chu dung mac dinh 5. */
    @GET("api/reports/top-products")
    Call<TopProductsResponse> reportTopProducts(@Query("from") String from,
                                                @Query("to") String to,
                                                @Query("limit") String limit);

    /** Chi OWNER duoc goi. Ton kho hien tai, khong theo khoang ngay. */
    @GET("api/reports/low-stock")
    Call<LowStockReportResponse> reportLowStock(@Query("limit") String limit);

    /** Chi OWNER duoc goi. Danh sach moi tai khoan, khong co mat khau. */
    @GET("api/users")
    Call<List<StaffResponse>> users();

    /** Chi OWNER duoc goi. May chu luon tao tai khoan STAFF; nhan vien dang nhap duoc ngay. */
    @POST("api/users")
    Call<StaffResponse> createUser(@Body StaffCreateRequest request);

    /** Chi OWNER duoc goi. Khoa se thu hoi moi phien dang nhap cua tai khoan do. */
    @PATCH("api/users/{id}/status")
    Call<StaffResponse> setUserStatus(@Path("id") long id, @Body StatusRequest request);

    /** Chi OWNER duoc goi, khong dung duoc cho tai khoan OWNER. */
    @PATCH("api/users/{id}/reset-password")
    Call<MessageResponse> resetUserPassword(@Path("id") long id, @Body StaffResetRequest request);
}