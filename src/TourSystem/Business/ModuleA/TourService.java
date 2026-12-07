package TourSystem.Business.ModuleA;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

import TourSystem.Data.IRepository;
import TourSystem.Domain.Common.Validators;
import TourSystem.Domain.ModuleA.Destination;
import TourSystem.Domain.ModuleA.ItineraryDay;
import TourSystem.Domain.ModuleA.Tour;
import TourSystem.Exceptions.BusinessRuleException;
import TourSystem.Exceptions.ValidationException;

public class TourService implements ITourService {
    private final IRepository<Tour> tourRepo;
    private final IDestinationService destinationService;

    public TourService(IRepository<Tour> tourRepo, IDestinationService destinationService) {
        this.tourRepo = Objects.requireNonNull(tourRepo, "tourRepo");
        this.destinationService = Objects.requireNonNull(destinationService, "destinationService");
    }

    @Override
    public Tour AddTour(Tour tour) {
        Objects.requireNonNull(tour, "tour");
        ensureUniqueTourCode(tour, null);
        tourRepo.Add(tour);
        return tour;
    }

    @Override
    public Tour UpdateTour(Tour tour) {
        Objects.requireNonNull(tour, "tour");
        tourRepo.GetById(tour.getId());
        ensureUniqueTourCode(tour, tour.getId());
        tourRepo.Update(tour);
        return tour;
    }

    @Override
    public Tour DiscontinueTour(String id) {
        Tour tour = tourRepo.GetById(Validators.requireText(id, "Mã tour"));
        tour.Discontinue();
        tourRepo.Update(tour);
        return tour;
    }

    @Override
    public List<Tour> SearchTours(String criteria) {
        if (criteria == null || criteria.isBlank()) return tourRepo.GetAll();
        String keyword = criteria.trim().toLowerCase(Locale.ROOT);
        return tourRepo.Find(tour -> contains(tour.getTourCode(), keyword)
                || contains(tour.getName(), keyword)
                || contains(tour.getDescription(), keyword));
    }

    @Override
    public Tour AssignDestinations(String tourId, List<String> destinationIds) {
        Tour tour = tourRepo.GetById(Validators.requireText(tourId, "Mã tour"));
        if (destinationIds == null) throw new ValidationException("Danh sách điểm đến không được null");

        Set<String> normalizedIds = new LinkedHashSet<>();
        for (String destinationId : destinationIds) {
            String id = Validators.requireText(destinationId, "Mã điểm đến");
            if (!normalizedIds.add(id)) {
                throw new BusinessRuleException("Danh sách có mã điểm đến bị trùng: " + id);
            }
            Destination destination = destinationService.GetDestinationById(id);
            if (!destination.IsActive()) {
                throw new BusinessRuleException("Điểm đến đã ngừng hoạt động: " + id);
            }
        }

        tour.AssignDestinations(new ArrayList<>(normalizedIds));
        tourRepo.Update(tour);
        return tour;
    }

    @Override
    public Tour AddItineraryDay(String tourId, ItineraryDay day) {
        Tour tour = tourRepo.GetById(Validators.requireText(tourId, "Mã tour"));
        tour.AddItineraryDay(day);
        tourRepo.Update(tour);
        return tour;
    }

    @Override
    public Tour UpdateItineraryDay(String tourId, ItineraryDay day) {
        Tour tour = tourRepo.GetById(Validators.requireText(tourId, "Mã tour"));
        tour.updateItineraryDay(day);
        tourRepo.Update(tour);
        return tour;
    }

    @Override
    public Tour RemoveItineraryDay(String tourId, int dayNo) {
        Tour tour = tourRepo.GetById(Validators.requireText(tourId, "Mã tour"));
        tour.RemoveItineraryDay(dayNo);
        tourRepo.Update(tour);
        return tour;
    }

    @Override
    public Tour SetPricingAndCapacity(String id, BigDecimal price, int capacity) {
        Tour tour = tourRepo.GetById(Validators.requireText(id, "Mã tour"));
        tour.SetPricingAndCapacity(price, capacity);
        tourRepo.Update(tour);
        return tour;
    }

    private void ensureUniqueTourCode(Tour candidate, String excludedId) {
        String code = candidate.getTourCode().trim();
        boolean duplicate = !tourRepo.Find(existing -> !existing.getId().equals(excludedId)
            && existing.getTourCode().equalsIgnoreCase(code)).isEmpty();
        if (duplicate) throw new BusinessRuleException("Mã tour đã được sử dụng: " + code);
    }

    private static boolean contains(String value, String keyword) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(keyword);
    }
}
