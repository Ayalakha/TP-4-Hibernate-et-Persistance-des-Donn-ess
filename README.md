# TP Hibernate et persistance des données

Ce TP met en place une application Java utilisant Hibernate et MySQL pour gérer la persistance des entités `Salle` et `Machine`.

## Objectifs

- Comprendre le fonctionnement d'un ORM (Object-Relational Mapping).
- Configurer Hibernate avec Maven et un fichier XML.
- Organiser l'application en couches : entités, DAO et services.
- Valider les opérations CRUD avec JUnit 5.
- Écrire une requête HQL typée.

## Prérequis

- JDK 11 ou supérieur.
- Maven.
- Un IDE Java (IntelliJ IDEA, Eclipse ou NetBeans).
- Un serveur MySQL opérationnel.

## Projet prêt à exécuter

L'implémentation est organisée selon la structure Maven :

```text
src/main/java/dao/          Interface générique et DAO Salle/Machine
src/main/java/entities/     Entités JPA et association Salle-Machine
src/main/java/services/     Services de persistance
src/main/java/util/         Initialisation de la SessionFactory
src/main/resources/         Configuration Hibernate pour MySQL
src/test/java/              Tests CRUD et recherche HQL
src/test/resources/         Configuration H2 isolée pour les tests
```

Les tests utilisent une base H2 en mémoire : ils ne nécessitent donc pas de serveur MySQL. Lancez-les avec :

```bash
mvn test
```

### Preuve d'exécution

Résultat de `mvn clean test` : **2 tests, 0 échec, BUILD SUCCESS**. La sortie complète, avec les requêtes SQL générées par Hibernate (INSERT, SELECT, UPDATE, DELETE et la requête HQL `findByMarque`), est dans [`docs/execution-tests.txt`](docs/execution-tests.txt). Les tests sont aussi relancés automatiquement par GitHub Actions à chaque push (onglet *Actions*).

- `salleSupportsCreateReadUpdateAndDelete` : CRUD complet sur `Salle`.
- `machineCrudRelationshipAndBrandSearchWork` : CRUD sur `Machine`, association `Salle`–`Machine` et recherche HQL par marque.

Pour lancer `test.MainTest` contre MySQL, créez la base `db_tp_hibernate` et adaptez les paramètres de connexion dans `src/main/resources/hibernate.cfg.xml`. Vous pouvez aussi définir `HIBERNATE_DB_URL`, `HIBERNATE_DB_USERNAME` et `HIBERNATE_DB_PASSWORD` dans l'environnement; ces variables remplacent les paramètres correspondants du fichier.

## 1. Dépendances Maven

Ajoutez ces dépendances à la section `<dependencies>` de `pom.xml` :

```xml
<dependencies>
    <dependency>
        <groupId>org.hibernate</groupId>
        <artifactId>hibernate-core</artifactId>
        <version>5.6.15.Final</version>
    </dependency>

    <dependency>
        <groupId>mysql</groupId>
        <artifactId>mysql-connector-java</artifactId>
        <version>8.0.33</version>
    </dependency>

    <dependency>
        <groupId>org.junit.jupiter</groupId>
        <artifactId>junit-jupiter</artifactId>
        <version>5.9.2</version>
        <scope>test</scope>
    </dependency>
</dependencies>
```

Rechargez le projet Maven dans votre IDE. Si votre version de Maven ne lance pas automatiquement les tests JUnit 5, configurez le plugin Surefire dans le projet.

## 2. Interface DAO générique

Créez `src/main/java/dao/IDao.java` :

```java
package dao;

import java.util.List;

public interface IDao<T> {
    boolean create(T o);
    boolean delete(T o);
    boolean update(T o);
    T getById(int id);
    List<T> getAll();
}
```

Cette interface définit un contrat commun pour les opérations de persistance.

## 3. Entités `Salle` et `Machine`

Créez les classes dans `src/main/java/entities`. La relation est bidirectionnelle : une salle contient plusieurs machines et chaque machine appartient à une salle.

`Salle.java` :

```java
package entities;

import javax.persistence.*;
import java.util.List;

@Entity
@Table(name = "salles")
public class Salle {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;

    private String code;
    private String libelle;

    @OneToMany(mappedBy = "salle", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<Machine> machines;

    public Salle() {}

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public String getLibelle() { return libelle; }
    public void setLibelle(String libelle) { this.libelle = libelle; }
    public List<Machine> getMachines() { return machines; }
    public void setMachines(List<Machine> machines) { this.machines = machines; }
}
```

`Machine.java` :

```java
package entities;

import javax.persistence.*;

@Entity
@Table(name = "machines")
public class Machine {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;

    private String ref;
    private String marque;

    @ManyToOne
    @JoinColumn(name = "salle_id")
    private Salle salle;

    public Machine() {}

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getRef() { return ref; }
    public void setRef(String ref) { this.ref = ref; }
    public String getMarque() { return marque; }
    public void setMarque(String marque) { this.marque = marque; }
    public Salle getSalle() { return salle; }
    public void setSalle(Salle salle) { this.salle = salle; }
}
```

## 4. Configuration Hibernate

Créez la base de données MySQL `db_tp_hibernate`, puis ajoutez `src/main/resources/hibernate.cfg.xml` :

```xml
<?xml version="1.0" encoding="UTF-8"?>
<!DOCTYPE hibernate-configuration PUBLIC
        "-//Hibernate/Hibernate Configuration DTD 3.0//EN"
        "http://www.hibernate.org/dtd/hibernate-configuration-3.0.dtd">
<hibernate-configuration>
    <session-factory>
        <property name="connection.driver_class">com.mysql.cj.jdbc.Driver</property>
        <property name="connection.url">jdbc:mysql://localhost:3306/db_tp_hibernate?useSSL=false&amp;serverTimezone=UTC</property>
        <property name="connection.username">root</property>
        <property name="connection.password"></property>
        <property name="dialect">org.hibernate.dialect.MySQL8Dialect</property>
        <property name="hbm2ddl.auto">update</property>
        <property name="show_sql">true</property>
        <property name="format_sql">true</property>

        <mapping class="entities.Salle"/>
        <mapping class="entities.Machine"/>
    </session-factory>
</hibernate-configuration>
```

Adaptez l'utilisateur et le mot de passe à votre installation MySQL. Dans un projet réel, ne stockez pas les secrets dans un fichier versionné. `hbm2ddl.auto=update` demande à Hibernate de mettre à jour le schéma au démarrage.

## 5. Utilitaire Hibernate

Créez `src/main/java/util/HibernateUtil.java` pour centraliser la `SessionFactory` :

```java
package util;

import org.hibernate.SessionFactory;
import org.hibernate.cfg.Configuration;

public final class HibernateUtil {
    private static final SessionFactory SESSION_FACTORY = buildSessionFactory();

    private HibernateUtil() {}

    private static SessionFactory buildSessionFactory() {
        try {
            return new Configuration().configure().buildSessionFactory();
        } catch (Throwable ex) {
            System.err.println("Échec de la création de la SessionFactory : " + ex);
            throw new ExceptionInInitializerError(ex);
        }
    }

    public static SessionFactory getSessionFactory() {
        return SESSION_FACTORY;
    }
}
```

La `SessionFactory` est partagée pendant la durée de vie de l'application. Fermez-la à l'arrêt de l'application si celle-ci a un cycle de vie explicite.

## 6. DAO concret

Créez `src/main/java/dao/SalleDao.java` :

```java
package dao;

import entities.Salle;
import org.hibernate.Session;
import org.hibernate.Transaction;
import util.HibernateUtil;

import java.util.List;

public class SalleDao implements IDao<Salle> {
    @Override
    public boolean create(Salle salle) {
        Transaction tx = null;
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            tx = session.beginTransaction();
            session.save(salle);
            tx.commit();
            return true;
        } catch (Exception e) {
            if (tx != null) {
                tx.rollback();
            }
            e.printStackTrace();
            return false;
        }
    }

    @Override
    public boolean delete(Salle salle) {
        Transaction tx = null;
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            tx = session.beginTransaction();
            session.delete(salle);
            tx.commit();
            return true;
        } catch (Exception e) {
            if (tx != null) {
                tx.rollback();
            }
            e.printStackTrace();
            return false;
        }
    }

    @Override
    public boolean update(Salle salle) {
        Transaction tx = null;
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            tx = session.beginTransaction();
            session.update(salle);
            tx.commit();
            return true;
        } catch (Exception e) {
            if (tx != null) {
                tx.rollback();
            }
            e.printStackTrace();
            return false;
        }
    }

    @Override
    public Salle getById(int id) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.get(Salle.class, id);
        }
    }

    @Override
    public List<Salle> getAll() {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.createQuery("from Salle", Salle.class).list();
        }
    }
}
```

Reprenez ce modèle pour implémenter `MachineDao`. Lorsqu'une opération comporte plusieurs écritures, regroupez-les dans une même transaction. En cas d'échec, effectuez un rollback et signalez l'erreur à l'appelant.

## 7. Couche service

Créez `src/main/java/services/SalleService.java` :

```java
package services;

import dao.IDao;
import dao.SalleDao;
import entities.Salle;

import java.util.List;

public class SalleService implements IDao<Salle> {
    private final IDao<Salle> dao = new SalleDao();

    @Override
    public boolean create(Salle salle) { return dao.create(salle); }

    @Override
    public boolean delete(Salle salle) { return dao.delete(salle); }

    @Override
    public boolean update(Salle salle) { return dao.update(salle); }

    @Override
    public Salle getById(int id) { return dao.getById(id); }

    @Override
    public List<Salle> getAll() { return dao.getAll(); }
}
```

Créez également `MachineService` sur le même principe, en utilisant `MachineDao`.

## 8. Première insertion

Créez `src/main/java/test/MainTest.java` :

```java
package test;

import entities.Machine;
import entities.Salle;
import services.MachineService;
import services.SalleService;

public class MainTest {
    public static void main(String[] args) {
        SalleService salleService = new SalleService();
        MachineService machineService = new MachineService();

        Salle salle = new Salle();
        salle.setCode("S1");
        salle.setLibelle("Salle Informatique");

        if (!salleService.create(salle)) {
            throw new IllegalStateException("La création de la salle a échoué");
        }

        Machine machine = new Machine();
        machine.setRef("M-101");
        machine.setMarque("Dell");
        machine.setSalle(salle);

        if (!machineService.create(machine)) {
            throw new IllegalStateException("La création de la machine a échoué");
        }

        System.out.println("Données insérées avec succès !");
    }
}
```

Lancez cette classe et vérifiez que les tables `salles` et `machines` sont créées et alimentées dans MySQL.

## 9. Test JUnit 5

Placez le test dans `src/test/java/services/SalleServiceTest.java` :

```java
package services;

import entities.Salle;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

public class SalleServiceTest {
    @Test
    public void testCreateSalle() {
        SalleService service = new SalleService();
        Salle salle = new Salle();
        salle.setCode("S2");
        salle.setLibelle("Salle Réseau");

        Assertions.assertTrue(service.create(salle),
                "La création de la salle doit réussir");
    }
}
```

Exécutez le test avec votre IDE ou Maven. Ce test nécessite une base MySQL accessible et configurée comme dans `hibernate.cfg.xml`.

## 10. Recherche HQL par marque

Ajoutez cette méthode à `MachineDao` :

```java
public List<Machine> findByMarque(String marque) {
    try (Session session = HibernateUtil.getSessionFactory().openSession()) {
        return session.createQuery(
                        "from Machine m where m.marque = :marque", Machine.class)
                .setParameter("marque", marque)
                .list();
    }
}
```

HQL utilise les noms des entités et de leurs propriétés, plutôt que les noms des tables et colonnes SQL. Le paramètre nommé évite de concaténer directement la valeur recherchée dans la requête.

## 11. Transactions et gestion des erreurs

Une transaction protège un ensemble d'opérations d'écriture. Si une opération échoue avant le commit, annulez la transaction :

```java
Transaction tx = null;
try (Session session = HibernateUtil.getSessionFactory().openSession()) {
    tx = session.beginTransaction();
    // Effectuer les opérations de persistance.
    tx.commit();
} catch (Exception e) {
    if (tx != null && tx.isActive()) {
        tx.rollback();
    }
    throw new RuntimeException("Erreur transactionnelle", e);
}
```

## Bilan et pistes d'approfondissement

Dans ce TP, vous avez configuré Hibernate avec `hibernate.cfg.xml`, créé des entités et leur association `One-to-Many` / `Many-to-One`, séparé la persistance de la logique de service avec des DAO, et testé une opération CRUD avec JUnit.

Pour aller plus loin, explorez le chargement `LAZY` et `EAGER`, un pool de connexions tel que HikariCP et les architectures de persistance plus avancées.

### Ressources

- [Documentation Hibernate ORM](https://hibernate.org/orm/documentation/)
- [Documentation Jakarta Persistence](https://jakarta.ee/specifications/persistence/)
- [Documentation JUnit 5](https://junit.org/junit5/docs/current/user-guide/)
