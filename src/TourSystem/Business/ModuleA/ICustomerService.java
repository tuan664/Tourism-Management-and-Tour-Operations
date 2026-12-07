package TourSystem.Business.ModuleA;

import java.util.List;

import TourSystem.Domain.ModuleA.Booking;
import TourSystem.Domain.ModuleC.Customer;

public interface ICustomerService {
    Customer AddCustomer(Customer customer);
    Customer UpdateCustomer(Customer customer);
    List<Customer> SearchCustomers(String keyword);
    List<Booking> GetBookingHistory(String customerId);
}
