package test;

import entities.Machine;
import entities.Salle;
import services.MachineService;
import services.SalleService;
import util.HibernateUtil;

public final class MainTest {
    private MainTest() {
    }

    public static void main(String[] args) {
        try {
            Salle salle = new Salle("S1", "Salle Informatique");
            SalleService salleService = new SalleService();
            if (!salleService.create(salle)) {
                throw new IllegalStateException("La création de la salle a échoué");
            }

            Machine machine = new Machine("M-101", "Dell", salle);
            MachineService machineService = new MachineService();
            if (!machineService.create(machine)) {
                throw new IllegalStateException("La création de la machine a échoué");
            }

            System.out.println("Données insérées avec succès !");
        } finally {
            HibernateUtil.shutdown();
        }
    }
}
