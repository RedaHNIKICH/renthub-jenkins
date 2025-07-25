package fr.norsys.renthub.backend.auth.repositories;

import fr.norsys.renthub.backend.auth.models.User;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<User, Long> {

    boolean existsByEmail(String email);
}
