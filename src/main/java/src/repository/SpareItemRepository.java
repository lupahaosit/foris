package src.repository;

import src.models.SpareItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface SpareItemRepository extends JpaRepository<SpareItem, String> {

}
