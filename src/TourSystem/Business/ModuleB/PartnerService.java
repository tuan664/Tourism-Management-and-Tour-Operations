package TourSystem.Business.ModuleB;

import TourSystem.Data.IRepository;
import TourSystem.Business.Contracts.IAuthorizationService;
import TourSystem.Domain.Enums.ActiveStatus;
import TourSystem.Domain.ModuleB.Partner;
import java.util.List;

public class PartnerService {
    private final IRepository<Partner> partnerRepo;
    private final IAuthorizationService authorization;
    public PartnerService(IRepository<Partner> partnerRepo, IAuthorizationService authorization) { this.partnerRepo = partnerRepo; this.authorization = java.util.Objects.requireNonNull(authorization); }
    public Partner addPartner(Partner partner) { authorization.ensurePermission("PARTNER_MANAGE"); partnerRepo.Add(partner); return partner; }
    public void updatePartner(String id, String name, String contact, String phone, String email) {
        authorization.ensurePermission("PARTNER_MANAGE");
        Partner p = partnerRepo.GetById(id); p.updateContact(name, contact, phone, email); partnerRepo.Update(p);
    }
    public void deactivatePartner(String id) { authorization.ensurePermission("PARTNER_MANAGE"); Partner p = partnerRepo.GetById(id); p.deactivate(); partnerRepo.Update(p); }
    public List<Partner> searchPartners(String keyword) {
        String q = keyword == null ? "" : keyword.trim().toLowerCase();
        return partnerRepo.Find(p -> q.isEmpty() || p.getName().toLowerCase().contains(q)
                || p.getContactPerson().toLowerCase().contains(q) || p.getPhone().toLowerCase().contains(q));
    }
    public void linkService(String partnerId, TourSystem.Domain.ModuleB.TravelService service) {
        authorization.ensurePermission("PARTNER_MANAGE");
        Partner partner = partnerRepo.GetById(partnerId);
        if (partner.getStatus() != ActiveStatus.ACTIVE) throw new IllegalStateException("Đối tác đang ngừng hoạt động");
        partner.addService(service); partnerRepo.Update(partner);
    }
    public Partner getPartner(String id) { return partnerRepo.GetById(id); }
    public boolean isActive(String id) { return getPartner(id).getStatus() == ActiveStatus.ACTIVE; }
}
