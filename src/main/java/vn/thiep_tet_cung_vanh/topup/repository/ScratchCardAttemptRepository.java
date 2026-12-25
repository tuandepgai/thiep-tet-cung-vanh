package vn.thiep_tet_cung_vanh.topup.repository;

import org.springframework.context.annotation.Profile;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.thiep_tet_cung_vanh.topup.entity.ScratchCardAttempt;

@Profile("!preview")
public interface ScratchCardAttemptRepository extends JpaRepository<ScratchCardAttempt, String> {
    boolean existsByReservedFingerprint(String fingerprint);
}
