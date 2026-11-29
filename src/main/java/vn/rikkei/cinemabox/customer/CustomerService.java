package vn.rikkei.cinemabox.customer;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.rikkei.cinemabox.common.ConflictException;
import vn.rikkei.cinemabox.common.PageResponse;
import vn.rikkei.cinemabox.common.ResourceNotFoundException;

@Service
@Transactional(readOnly = true)
public class CustomerService {

    private final CustomerRepository customerRepository;

    public CustomerService(CustomerRepository customerRepository) {
        this.customerRepository = customerRepository;
    }

    @Transactional
    public CustomerResponse create(CustomerRequest req) {
        if (customerRepository.existsByEmail(req.getEmail().trim())) {
            throw new ConflictException("Email đã tồn tại: " + req.getEmail());
        }
        Customer c = new Customer();
        c.setFullName(req.getFullName().trim());
        c.setEmail(req.getEmail().trim());
        if (req.getPhone() != null && !req.getPhone().isBlank()) {
            c.setPhone(req.getPhone().trim());
        }
        c.setMemberLevel(
                req.getMemberLevel() == null || req.getMemberLevel().isBlank()
                        ? "STANDARD"
                        : req.getMemberLevel().trim());
        return CustomerResponse.from(customerRepository.save(c));
    }

    public CustomerResponse getById(Long id) {
        Customer c = customerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy khách hàng id=" + id));
        return CustomerResponse.from(c);
    }

    public PageResponse<CustomerResponse> list(int page, int size) {
        Page<Customer> p = customerRepository.findAll(
                PageRequest.of(page, size, Sort.by("id").ascending()));
        return PageResponse.from(p.map(CustomerResponse::from));
    }
}