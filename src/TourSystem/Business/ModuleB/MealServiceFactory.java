package TourSystem.Business.ModuleB;
import TourSystem.Domain.ModuleB.*;
public final class MealServiceFactory extends TravelServiceFactory {
    @Override public TravelService createService(ServiceDto d) {
        if (d == null || d.getKind() != ServiceDto.Kind.MEAL) throw new IllegalArgumentException("ServiceDto không phải dịch vụ ăn uống");
        return new MealService(d.getName(), d.getPartnerId(), d.getUnitPrice(), d.getDescription(), d.isAvailable(), d.getDetail1(), d.getDetail2());
    }
}
