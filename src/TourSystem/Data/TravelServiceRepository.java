package TourSystem.Data;

import TourSystem.Domain.Common.BaseEntity;
import TourSystem.Domain.ModuleB.LodgingService;
import TourSystem.Domain.ModuleB.MealService;
import TourSystem.Domain.ModuleB.TransportService;
import TourSystem.Domain.ModuleB.TravelService;
import TourSystem.Exceptions.NotFoundException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/**
 * Adapter lưu từng loại TravelService vào một file riêng, tránh phải deserialize
 * abstract class bằng Gson khi JsonFileRepository chưa có polymorphic TypeAdapter.
 */
public final class TravelServiceRepository implements IRepository<TravelService> {
    private final IRepository<LodgingService> lodgingRepo;
    private final IRepository<MealService> mealRepo;
    private final IRepository<TransportService> transportRepo;

    public TravelServiceRepository(IRepository<LodgingService> lodgingRepo,
                                   IRepository<MealService> mealRepo,
                                   IRepository<TransportService> transportRepo) {
        this.lodgingRepo = lodgingRepo;
        this.mealRepo = mealRepo;
        this.transportRepo = transportRepo;
    }

    @Override public void Add(TravelService entity) {
        if (entity == null) throw new IllegalArgumentException("Dịch vụ không được null");
        if (exists(entity.getId())) throw new IllegalArgumentException("Id dịch vụ đã tồn tại: " + entity.getId());
        if (entity instanceof LodgingService service) lodgingRepo.Add(service);
        else if (entity instanceof MealService service) mealRepo.Add(service);
        else if (entity instanceof TransportService service) transportRepo.Add(service);
        else throw new IllegalArgumentException("Loại TravelService không được hỗ trợ: " + entity.getClass().getName());
    }
    @Override public void Update(TravelService entity) {
        if (entity == null || !exists(entity.getId())) throw new NotFoundException("Không tìm thấy dịch vụ cần cập nhật");
        if (entity instanceof LodgingService service) lodgingRepo.Update(service);
        else if (entity instanceof MealService service) mealRepo.Update(service);
        else if (entity instanceof TransportService service) transportRepo.Update(service);
        else throw new IllegalArgumentException("Loại TravelService không được hỗ trợ: " + entity.getClass().getName());
    }
    @Override public void Delete(String id) {
        if (!tryDelete(lodgingRepo, id) && !tryDelete(mealRepo, id) && !tryDelete(transportRepo, id))
            throw new NotFoundException("Không tìm thấy dịch vụ: " + id);
    }
    @Override public TravelService GetById(String id) {
        for (TravelService service : GetAll()) if (service.getId().equals(id)) return service;
        throw new NotFoundException("Không tìm thấy dịch vụ: " + id);
    }
    @Override public List<TravelService> GetAll() {
        List<TravelService> result = new ArrayList<>();
        result.addAll(lodgingRepo.GetAll()); result.addAll(mealRepo.GetAll()); result.addAll(transportRepo.GetAll());
        return result;
    }
    @Override public List<TravelService> Find(Predicate<TravelService> condition) {
        if (condition == null) throw new IllegalArgumentException("Điều kiện tìm kiếm không được null");
        return GetAll().stream().filter(condition).toList();
    }
    private boolean exists(String id) {
        return !lodgingRepo.Find(x -> x.getId().equals(id)).isEmpty()
                || !mealRepo.Find(x -> x.getId().equals(id)).isEmpty()
                || !transportRepo.Find(x -> x.getId().equals(id)).isEmpty();
    }
    private static boolean tryDelete(IRepository<? extends BaseEntity> repo, String id) {
        if (repo.Find(x -> x.getId().equals(id)).isEmpty()) return false;
        repo.Delete(id); return true;
    }
}
