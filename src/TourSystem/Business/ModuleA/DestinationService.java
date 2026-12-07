package TourSystem.Business.ModuleA;

import java.util.List;
import java.util.Locale;
import java.util.Objects;

import TourSystem.Data.IRepository;
import TourSystem.Domain.ModuleA.Destination;
import TourSystem.Exceptions.BusinessRuleException;

public class DestinationService implements IDestinationService {
    private final IRepository<Destination> destRepo;

    public DestinationService(IRepository<Destination> destRepo) {
        this.destRepo = Objects.requireNonNull(destRepo, "destRepo");
    }

    @Override
    public Destination AddDestination(Destination destination) {
        Objects.requireNonNull(destination, "destination");
        ensureUniqueDestination(destination, null);
        destRepo.Add(destination);
        return destination;
    }

    @Override
    public Destination UpdateDestination(Destination destination) {
        Objects.requireNonNull(destination, "destination");
        destRepo.GetById(destination.getId());
        ensureUniqueDestination(destination, destination.getId());
        destRepo.Update(destination);
        return destination;
    }

    @Override
    public Destination DeactivateDestination(String id) {
        Destination destination = GetDestinationById(id);
        destination.Deactivate();
        destRepo.Update(destination);
        return destination;
    }

    @Override
    public List<Destination> SearchDestinations(String keyword) {
        if (keyword == null || keyword.isBlank()) return destRepo.GetAll();
        String normalized = keyword.trim().toLowerCase(Locale.ROOT);
        return destRepo.Find(destination -> contains(destination.getId(), normalized)
                || contains(destination.getName(), normalized)
                || contains(destination.getCountry(), normalized)
                || contains(destination.getRegion(), normalized)
                || contains(destination.getDescription(), normalized));
    }

    @Override
    public Destination GetDestinationById(String id) {
        return destRepo.GetById(id);
    }

    private void ensureUniqueDestination(Destination candidate, String excludedId) {
        boolean duplicate = destRepo.Find(existing -> !existing.getId().equals(excludedId)
                && existing.getName().equalsIgnoreCase(candidate.getName())
                && existing.getCountry().equalsIgnoreCase(candidate.getCountry())).size() > 0;
        if (duplicate) {
            throw new BusinessRuleException("Điểm đến này đã tồn tại: " + candidate.getName());
        }
    }

    private static boolean contains(String value, String keyword) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(keyword);
    }
}
