package services;

import dao.MachineDao;
import entities.Machine;
import entities.Salle;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import util.HibernateUtil;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PersistenceIntegrationTest {
    private final SalleService salleService = new SalleService();
    private final MachineService machineService = new MachineService();

    @Test
    void salleSupportsCreateReadUpdateAndDelete() {
        Salle salle = new Salle("TEST-SALLE", "Salle avant mise à jour");
        assertTrue(salleService.create(salle));
        assertTrue(salle.getId() > 0);

        Salle loaded = salleService.getById(salle.getId());
        assertNotNull(loaded);
        assertEquals("TEST-SALLE", loaded.getCode());

        loaded.setLibelle("Salle mise à jour");
        assertTrue(salleService.update(loaded));
        assertEquals("Salle mise à jour", salleService.getById(loaded.getId()).getLibelle());
        assertTrue(salleService.getAll().stream().anyMatch(item -> item.getId() == loaded.getId()));

        assertTrue(salleService.delete(loaded));
        assertNull(salleService.getById(loaded.getId()));
    }

    @Test
    void machineCrudRelationshipAndBrandSearchWork() {
        Salle salle = new Salle("TEST-MACHINE-SALLE", "Salle des machines");
        assertTrue(salleService.create(salle));

        Machine machine = new Machine("TEST-M-101", "Dell", salle);
        assertTrue(machineService.create(machine));
        assertTrue(machine.getId() > 0);

        Machine loaded = machineService.getById(machine.getId());
        assertNotNull(loaded);
        assertEquals(salle.getId(), loaded.getSalle().getId());

        List<Machine> byBrand = new MachineDao().findByMarque("Dell");
        assertTrue(byBrand.stream().anyMatch(item -> item.getId() == loaded.getId()));

        loaded.setMarque("Lenovo");
        assertTrue(machineService.update(loaded));
        assertFalse(machineService.findByMarque("Dell").stream()
                .anyMatch(item -> item.getId() == loaded.getId()));
        assertTrue(machineService.findByMarque("Lenovo").stream()
                .anyMatch(item -> item.getId() == loaded.getId()));
        assertTrue(machineService.getAll().stream().anyMatch(item -> item.getId() == loaded.getId()));

        assertTrue(machineService.delete(loaded));
        assertNull(machineService.getById(loaded.getId()));
        salle.removeMachine(machine);
        assertTrue(salleService.delete(salle));
    }

    @AfterAll
    static void closeSessionFactory() {
        HibernateUtil.shutdown();
    }
}
