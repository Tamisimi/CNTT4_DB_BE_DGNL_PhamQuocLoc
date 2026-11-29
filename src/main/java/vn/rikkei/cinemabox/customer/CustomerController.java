package vn.rikkei.cinemabox.customer;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import vn.rikkei.cinemabox.common.BadRequestException;
import vn.rikkei.cinemabox.common.PageResponse;

@RestController
@RequestMapping("/api/customers")
public class CustomerController {

    private final CustomerService customerService;

    public CustomerController(CustomerService customerService) {
        this.customerService = customerService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CustomerResponse create(@Valid @RequestBody CustomerRequest request) {
        return customerService.create(request);
    }

    @GetMapping("/{id}")
    public CustomerResponse getById(@PathVariable Long id) {
        return customerService.getById(id);
    }

    @GetMapping
    public PageResponse<CustomerResponse> list(
            @RequestParam(defaultValue = "0") String page,
            @RequestParam(defaultValue = "10") String size) {
        int p;
        int s;
        try {
            p = Integer.parseInt(page);
            s = Integer.parseInt(size);
        } catch (NumberFormatException e) {
            throw new BadRequestException("page và size phải là số nguyên");
        }
        if (p < 0 || s < 1 || s > 50) {
            throw new BadRequestException("page >= 0, size từ 1 đến 50");
        }
        return customerService.list(p, s);
    }
}