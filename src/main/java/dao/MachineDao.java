package dao;

import entities.Machine;
import org.hibernate.Session;
import util.HibernateUtil;

import java.util.List;

public class MachineDao extends AbstractDao<Machine> {
    public MachineDao() {
        super(Machine.class);
    }

    @Override
    public boolean delete(Machine machine) {
        // Retirer la machine de la collection de sa salle : sinon le cascade ALL
        // de Salle.machines la re-sauvegarderait au moment du flush.
        return write(session -> {
            Machine managed = session.get(Machine.class, machine.getId());
            if (managed == null) {
                return;
            }
            if (managed.getSalle() != null) {
                managed.getSalle().getMachines().remove(managed);
            }
            session.delete(managed);
        });
    }

    public List<Machine> findByMarque(String marque) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.createQuery(
                            "from Machine machine where machine.marque = :marque", Machine.class)
                    .setParameter("marque", marque)
                    .list();
        }
    }
}
