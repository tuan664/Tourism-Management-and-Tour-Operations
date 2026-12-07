package TourSystem.Business.ModuleB;
import TourSystem.Domain.ModuleB.*;
public final class LodgingServiceFactory extends TravelServiceFactory {
    @Override public TravelService createService(ServiceDto d) {
        if (d == null || d.getKind() != ServiceDto.Kind.LODGING) throw new IllegalArgumentException("ServiceDto không phải dịch vụ lưu trú");
        return new LodgingService(d.getName(), d.getPartnerId(), d.getUnitPrice(), d.getDescription(), d.isAvailable(), d.getDetail1(), d.getNumber1(), d.getNumber2());
    }
}
