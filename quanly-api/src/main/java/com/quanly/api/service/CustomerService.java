package com.quanly.api.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.quanly.api.dto.CustomerDeleteResponse;
import com.quanly.api.dto.CustomerResponse;
import com.quanly.api.entity.Customer;
import com.quanly.api.exception.ApiException;
import com.quanly.api.repository.CustomerOrderRepository;
import com.quanly.api.repository.CustomerRepository;

@Service
public class CustomerService {

    private static final Pattern PHONE_PATTERN = Pattern.compile("^0[0-9]{9,10}$");
    private static final List<String> OPEN_STATUSES = List.of("DRAFT", "CONFIRMED", "SHIPPING");

    private final CustomerRepository customerRepository;
    private final CustomerOrderRepository orderRepository;

    public CustomerService(CustomerRepository customerRepository,
                           CustomerOrderRepository orderRepository) {
        this.customerRepository = customerRepository;
        this.orderRepository = orderRepository;
    }

    /** keyword rong = lay tat ca (toi da 200 khach chua xoa). Tim theo mot phan ho ten hoac so dien thoai. */
    @Transactional(readOnly = true)
    public List<CustomerResponse> search(String keyword) {
        String key = keyword == null ? "" : keyword.trim();
        return customerRepository
                .searchActive(key, PageRequest.of(0, 200))
                .stream()
                .map(CustomerResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public CustomerResponse get(Long id) {
        return CustomerResponse.from(findOrThrow(id));
    }

    @Transactional
    public CustomerResponse create(String fullName, String phone, String email,
                                   String address, String note) {
        String cleanPhone = normalizePhone(phone);
        checkPhoneFree(cleanPhone, null);
        Customer customer = new Customer();
        apply(customer, fullName, cleanPhone, email, address, note);
        customerRepository.save(customer);
        return CustomerResponse.from(customer);
    }

    @Transactional
    public CustomerResponse update(Long id, String fullName, String phone, String email,
                                   String address, String note) {
        Customer customer = findOrThrow(id);
        String cleanPhone = normalizePhone(phone);
        checkPhoneFree(cleanPhone, id);
        apply(customer, fullName, cleanPhone, email, address, note);
        customerRepository.save(customer);
        return CustomerResponse.from(customer);
    }

    /**
     * Xoa khach (chi OWNER, kiem o controller).
     * - Con don DRAFT, CONFIRMED hoac SHIPPING: 409, khong xoa.
     * - Chua tung co don: xoa han khoi bang.
     * - Da co don (chi con don xong hoac da huy): danh dau is_deleted, giu nguyen don cu.
     */
    @Transactional
    public CustomerDeleteResponse delete(Long id) {
        Customer customer = findOrThrow(id);
        if (orderRepository.existsByCustomerIdAndStatusIn(id, OPEN_STATUSES)) {
            throw new ApiException(409, "CUSTOMER_HAS_OPEN_ORDERS",
                    "Khách còn đơn chưa hoàn tất, hãy hoàn tất hoặc hủy đơn trước");
        }
        if (orderRepository.existsByCustomerId(id)) {
            customer.setDeleted(true);
            customer.setDeletedAt(LocalDateTime.now());
            customerRepository.save(customer);
            return new CustomerDeleteResponse("MARKED_DELETED",
                    "Khách đã có đơn hàng nên được ẩn khỏi danh sách, lịch sử đơn vẫn giữ nguyên");
        }
        customerRepository.delete(customer);
        return new CustomerDeleteResponse("DELETED", "Đã xóa khách hàng");
    }

    private void checkPhoneFree(String cleanPhone, Long selfId) {
        Optional<Customer> existing = customerRepository.findByPhone(cleanPhone);
        if (existing.isPresent() && !existing.get().getId().equals(selfId)) {
            if (existing.get().isDeleted()) {
                throw new ApiException(409, "PHONE_OF_DELETED_CUSTOMER",
                        "Số này thuộc khách đã xóa");
            }
            throw phoneExists();
        }
    }

    private static void apply(Customer customer, String fullName, String phone, String email,
                              String address, String note) {
        customer.setFullName(fullName.trim());
        customer.setPhone(phone);
        customer.setEmail(cleanOptional(email));
        customer.setAddress(cleanOptional(address));
        customer.setNote(cleanOptional(note));
    }

    /** Khach khong ton tai hoac da bi xoa deu bao 404. */
    private Customer findOrThrow(Long id) {
        return customerRepository.findById(id)
                .filter(customer -> !customer.isDeleted())
                .orElseThrow(() -> new ApiException(404, "CUSTOMER_NOT_FOUND", "Không tìm thấy khách hàng"));
    }

    /** Bo dau cach, cham, gach ngang, ngoac; doi dau +84 hoac 84 thanh 0; kiem tra dinh dang. */
    static String normalizePhone(String raw) {
        String phone = raw == null ? "" : raw.replaceAll("[\\s.\\-()]", "");
        if (phone.startsWith("+84")) {
            phone = "0" + phone.substring(3);
        } else if (phone.startsWith("84")) {
            phone = "0" + phone.substring(2);
        }
        if (!PHONE_PATTERN.matcher(phone).matches()) {
            throw new ApiException(400, "INVALID_PHONE",
                    "Số điện thoại không hợp lệ (10-11 chữ số, bắt đầu bằng 0 hoặc +84)");
        }
        return phone;
    }

    private static String cleanOptional(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    private static ApiException phoneExists() {
        return new ApiException(409, "PHONE_EXISTS", "Số điện thoại đã thuộc về khách hàng khác");
    }
}