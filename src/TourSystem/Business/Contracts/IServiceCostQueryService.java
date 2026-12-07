package TourSystem.Business.Contracts;

import TourSystem.Domain.ModuleB.ServiceCostEntry;
import java.util.List;

public interface IServiceCostQueryService {
    List<ServiceCostEntry> getCostEntries(String departureId);
}
