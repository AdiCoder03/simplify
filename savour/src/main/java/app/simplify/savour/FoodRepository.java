package app.simplify.savour;
import java.util.List;

public interface FoodRepository {
    List<Dish> all();
    void save(Dish dish);
    void remove(String id);
}
