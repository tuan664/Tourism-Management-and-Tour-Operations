package TourSystem.Data;

import TourSystem.Domain.Common.BaseEntity;
import TourSystem.Exceptions.NotFoundException;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.stream.Collectors;


/*Cài đặt lưu trong bộ nhớ, mắt khi tắt chương trình. Dùng cho Unit Test */
public class InMemoryRepository<T extends BaseEntity> implements IRepository<T>{
    protected final Map<String, T> items = new LinkedHashMap<>();
    
    @Override 
    public void Add(T entity){
        if (entity == null) throw new IllegalArgumentException("Thực thể không được null");
        String id = entity.getId();
        if (items.containsKey(id)){
            throw new IllegalArgumentException("Id đã tồn tại: " + id);
        }
        items.put(id, entity);
        try {
            onChanged();
        } catch (RuntimeException ex) {
            items.remove(id);
            throw ex;
        }
    }

    @Override 
    public void Update(T entity){
        if (entity == null || !items.containsKey(entity.getId())) throw new NotFoundException("Không tìm thấy thực thể để cập nhật");
        String id = entity.getId();
        T previous = items.get(id);
        items.put(id, entity);
        try {
            onChanged();
        } catch (RuntimeException ex) {
            items.put(id, previous);
            throw ex;
        }
    }
    
    @Override 
    public void Delete(String id){
        T removed = items.remove(id);
        if (removed == null) throw new NotFoundException("Không tìm thấy id: " + id);
        try {
            onChanged();
        } catch (RuntimeException ex) {
            items.put(id, removed);
            throw ex;
        }
    }

    @Override 
    public T GetById(String id){
        T entity = items.get(id);
        if (entity == null ) throw new NotFoundException("Không tìm thấy id: " + id);
        return entity;
    }

    @Override 
    public List<T> GetAll(){
        return new ArrayList<>(items.values());
    }
    
    @Override 
    public  List<T> Find(Predicate<T> condition){
        if (condition == null) throw new IllegalArgumentException("Điều kiện tìm kiếm không được null");
        return items.values().stream().filter(condition).collect(Collectors.toList());
    }
    /*Lớp con ghi đề để làm việc sau mỗi thay đổi */
    protected  void onChanged(){};

}
