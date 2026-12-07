package TourSystem.Business.ModuleA;

import java.util.List;
import java.util.Locale;
import java.util.Objects;

import TourSystem.Business.Contracts.IBookingQueryService;
import TourSystem.Data.IRepository;
import TourSystem.Domain.Common.Validators;
import TourSystem.Domain.ModuleA.Booking;
import TourSystem.Domain.ModuleC.Customer;
import TourSystem.Exceptions.BusinessRuleException;

public class CustomerService implements ICustomerService {
    private final IRepository<Customer> customerRepo;
    private final IBookingQueryService bookingQuery;

    public CustomerService(IRepository<Customer> customerRepo, IBookingQueryService bookingQuery) {
        this.customerRepo = Objects.requireNonNull(customerRepo, "customerRepo");
        this.bookingQuery = Objects.requireNonNull(bookingQuery, "bookingQuery");
    }

    @Override
    public Customer AddCustomer(Customer customer) {
        Objects.requireNonNull(customer, "customer");
        ensureUniqueCustomer(customer, null);
        customerRepo.Add(customer);
        return customer;
    }

    @Override
    public Customer UpdateCustomer(Customer customer) {
        Objects.requireNonNull(customer, "customer");
        customerRepo.GetById(customer.getId());
        ensureUniqueCustomer(customer, customer.getId());
        customerRepo.Update(customer);
        return customer;
    }

    @Override
    public List<Customer> SearchCustomers(String keyword) {
        if (keyword == null || keyword.isBlank()) return customerRepo.GetAll();
        String normalized = keyword.trim().toLowerCase(Locale.ROOT);
        return customerRepo.Find(customer -> contains(customer.getId(), normalized)
                || contains(customer.getFullName(), normalized)
                || contains(customer.getPhone(), normalized)
                || contains(customer.getEmail(), normalized)
                || contains(customer.IdentityNo(), normalized)
                || contains(customer.getAddress(), normalized));
    }

    @Override
    public List<Booking> GetBookingHistory(String customerId) {
        String id = Validators.requireText(customerId, "Mã khách hàng");
        customerRepo.GetById(id);
        return bookingQuery.getBookingsByCustomerId(id);
    }

    private void ensureUniqueCustomer(Customer candidate, String excludedId) {
        String email = candidate.getEmail();
        String identityNo = candidate.IdentityNo();
        boolean duplicate = customerRepo.Find(existing -> !existing.getId().equals(excludedId)
                && ((hasText(email) && email.equalsIgnoreCase(existing.getEmail()))
                    || (hasText(identityNo) && identityNo.equalsIgnoreCase(existing.IdentityNo())))).size() > 0;
        if (duplicate) {
            throw new BusinessRuleException("Email hoặc số định danh đã được dùng cho khách hàng khác");
        }
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private static boolean contains(String value, String keyword) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(keyword);
    }
}
