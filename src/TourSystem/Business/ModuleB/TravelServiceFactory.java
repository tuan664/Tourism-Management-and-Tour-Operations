package TourSystem.Business.ModuleB;

import TourSystem.Domain.ModuleB.ServiceDto;
import TourSystem.Domain.ModuleB.TravelService;

public abstract class TravelServiceFactory {
    public abstract TravelService createService(ServiceDto dto);
}
