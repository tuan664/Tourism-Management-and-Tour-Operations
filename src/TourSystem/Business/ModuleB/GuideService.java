package TourSystem.Business.ModuleB;

import TourSystem.Data.IRepository;
import TourSystem.Business.Contracts.IAuthorizationService;
import TourSystem.Domain.Enums.GuideStatus;
import TourSystem.Domain.ModuleB.TourGuide;
import java.util.List;

public class GuideService {
    private final IRepository<TourGuide> guideRepo;
    private final IAuthorizationService authorization;
    public GuideService(IRepository<TourGuide> guideRepo, IAuthorizationService authorization) { this.guideRepo = guideRepo; this.authorization = java.util.Objects.requireNonNull(authorization); }
    public TourGuide addGuide(TourGuide guide) { authorization.ensurePermission("GUIDE_MANAGE"); guideRepo.Add(guide); return guide; }
    public void updateGuideStatus(String guideId, GuideStatus status) {
        authorization.ensurePermission("GUIDE_MANAGE");
        TourGuide guide = guideRepo.GetById(guideId); guide.setStatus(status); guideRepo.Update(guide);
    }
    public void updateQualifications(String guideId, List<String> languages, List<String> specialties) {
        authorization.ensurePermission("GUIDE_MANAGE");
        TourGuide guide = guideRepo.GetById(guideId); guide.updateQualifications(languages, specialties); guideRepo.Update(guide);
    }
    public List<TourGuide> searchGuides(String keyword) {
        String q = keyword == null ? "" : keyword.trim().toLowerCase();
        return guideRepo.Find(g -> q.isEmpty() || g.getFullName().toLowerCase().contains(q)
                || g.getLicenseNo().toLowerCase().contains(q) || g.getSpecialties().stream().anyMatch(s -> s.toLowerCase().contains(q)));
    }
    public TourGuide getGuide(String guideId) { return guideRepo.GetById(guideId); }
    public List<TourGuide> getActiveGuides() { return guideRepo.Find(TourGuide::isAvailableForAssignment); }
}
