package src.services;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import src.models.SpareItem;
import src.repository.SpareItemRepository;

import java.util.List;

@Service
@RequiredArgsConstructor
public class SpareItemPersistService {
    private final SpareItemRepository spareItemRepository;

    public void saveAll(List<SpareItem> items) {
        spareItemRepository.saveAll(items);
    }

    public List<SpareItem> findAll() {
        return spareItemRepository.findAll();
    }
}