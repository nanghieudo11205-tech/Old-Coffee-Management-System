package com.qlcafe.backend.service;

import com.qlcafe.backend.entity.CafeTable;
import com.qlcafe.backend.repository.CafeTableRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CafeTableServiceTest {

    @Mock
    private CafeTableRepository cafeTableRepository;

    @InjectMocks
    private CafeTableService cafeTableService;

    @Test
    void getAllTables_shouldExcludeDeletedTables() {
        List<CafeTable> expected = List.of(
                new CafeTable(1, "Bàn 1", "AVAILABLE"),
                new CafeTable(2, "Bàn 2", "OCCUPIED")
        );
        when(cafeTableRepository.findByStatusNot("DELETED")).thenReturn(expected);

        List<CafeTable> result = cafeTableService.getAllTables();

        assertEquals(2, result.size());
        verify(cafeTableRepository).findByStatusNot("DELETED");
    }

    @Test
    void updateTable_shouldRenameAvailableTable() {
        CafeTable table = new CafeTable(1, "Bàn 1", "AVAILABLE");
        when(cafeTableRepository.findById(1)).thenReturn(Optional.of(table));
        when(cafeTableRepository.existsByNameIgnoreCaseAndStatusNotAndIdNot("Bàn VIP 1", "DELETED", 1))
                .thenReturn(false);
        when(cafeTableRepository.save(any(CafeTable.class))).thenAnswer(inv -> inv.getArgument(0));

        CafeTable updated = cafeTableService.updateTable(1, "Bàn VIP 1");

        assertEquals("Bàn VIP 1", updated.getName());
        verify(cafeTableRepository).save(table);
    }

    @Test
    void updateTable_shouldThrowWhenTableOccupied() {
        CafeTable occupiedTable = new CafeTable(1, "Bàn 1", "OCCUPIED");
        when(cafeTableRepository.findById(1)).thenReturn(Optional.of(occupiedTable));

        RuntimeException ex = assertThrows(
                RuntimeException.class,
                () -> cafeTableService.updateTable(1, "Bàn Mới")
        );

        assertEquals("Bàn đang có khách. Không thể sửa hoặc xóa", ex.getMessage());
        verify(cafeTableRepository, never()).save(any());
    }

    @Test
    void updateTable_shouldThrowWhenDuplicateNameExists() {
        CafeTable table = new CafeTable(1, "Bàn 1", "AVAILABLE");
        when(cafeTableRepository.findById(1)).thenReturn(Optional.of(table));
        when(cafeTableRepository.existsByNameIgnoreCaseAndStatusNotAndIdNot("Bàn 2", "DELETED", 1))
                .thenReturn(true);

        RuntimeException ex = assertThrows(
                RuntimeException.class,
                () -> cafeTableService.updateTable(1, "Bàn 2")
        );

        assertEquals("Tên bàn đã tồn tại", ex.getMessage());
        verify(cafeTableRepository, never()).save(any());
    }

    @Test
    void deleteTable_shouldSoftDeleteAvailableTable() {
        CafeTable table = new CafeTable(1, "Bàn 1", "AVAILABLE");
        when(cafeTableRepository.findById(1)).thenReturn(Optional.of(table));
        when(cafeTableRepository.save(any(CafeTable.class))).thenAnswer(inv -> inv.getArgument(0));

        CafeTable deleted = cafeTableService.deleteTable(1);

        assertEquals("DELETED", deleted.getStatus());
        verify(cafeTableRepository).save(table);
        verify(cafeTableRepository, never()).deleteById(any());
    }

    @Test
    void deleteTable_shouldThrowWhenTableOccupied() {
        CafeTable occupiedTable = new CafeTable(1, "Bàn 1", "OCCUPIED");
        when(cafeTableRepository.findById(1)).thenReturn(Optional.of(occupiedTable));

        RuntimeException ex = assertThrows(
                RuntimeException.class,
                () -> cafeTableService.deleteTable(1)
        );

        assertEquals("Bàn đang có khách. Không thể sửa hoặc xóa", ex.getMessage());
        verify(cafeTableRepository, never()).save(any());
    }
}
