package TourSystem.Business.ModuleB;

import TourSystem.Data.IRepository;
import TourSystem.Business.Contracts.IAuthorizationService;
import TourSystem.Domain.ModuleB.*;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public class ServiceCatalogService {
    private final IRepository<TravelService> serviceRepo;
    private final PartnerService partnerService;
    private final IAuthorizationService authorization;
    private final Map<ServiceDto.Kind, TravelServiceFactory> factories = new EnumMap<>(ServiceDto.Kind.class);
    public ServiceCatalogService(IRepository<TravelService> serviceRepo, PartnerService partnerService, IAuthorizationService authorization) {
        this.serviceRepo = serviceRepo; this.partnerService = partnerService; this.authorization = java.util.Objects.requireNonNull(authorization);
        factories.put(ServiceDto.Kind.LODGING, new LodgingServiceFactory());
        factories.put(ServiceDto.Kind.MEAL, new MealServiceFactory());
        factories.put(ServiceDto.Kind.TRANSPORT, new TransportServiceFactory());
    }
    public TravelService addService(ServiceDto dto) {
        authorization.ensurePermission("PARTNER_MANAGE");
        TravelServiceFactory factory = factories.get(dto == null ? null : dto.getKind());
        if (factory == null) throw new IllegalArgumentException("Không hỗ trợ loại dịch vụ");
        TravelService service = factory.createService(dto);
        if (partnerService != null && !partnerService.isActive(dto.getPartnerId())) throw new IllegalStateException("Đối tác không hoạt động hoặc không tồn tại");
        serviceRepo.Add(service);
        if (partnerService != null) {
            try { partnerService.linkService(dto.getPartnerId(), service); }
            catch (RuntimeException ex) { serviceRepo.Delete(service.getId()); throw ex; }
        }
        return service;
    }
    public void updateService(String id, String name, java.math.BigDecimal price, String description, boolean available) {
        authorization.ensurePermission("PARTNER_MANAGE");
        TravelService service = serviceRepo.GetById(id);
        if (partnerService != null && !partnerService.isActive(service.getPartnerId())) throw new IllegalStateException("Đối tác đang ngừng hoạt động");
        service.updateInfo(name, price, description, available); serviceRepo.Update(service);
    }
    public List<TravelService> searchServices(String keyword) {
        String q = keyword == null ? "" : keyword.trim().toLowerCase();
        return serviceRepo.Find(s -> q.isEmpty() || s.getName().toLowerCase().contains(q) || s.getDescription().toLowerCase().contains(q));
    }
    public TravelService getService(String id) { return serviceRepo.GetById(id); }
    public TravelService getReservableService(String id) {
        TravelService service = getService(id);
        if (!service.isAvailable()) throw new IllegalStateException("Dịch vụ đã ngừng cung cấp");
        if (partnerService != null && !partnerService.isActive(service.getPartnerId()))
            throw new IllegalStateException("Đối tác của dịch vụ không còn hoạt động");
        return service;
    }
}
