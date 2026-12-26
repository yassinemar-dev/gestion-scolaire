package com.gestionscolaire.config;

import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;

class SecurityConfigTest {

    @Test
    void le_mot_de_passe_est_hache_en_bcrypt_avec_sel_aleatoire() {
        PasswordEncoder encodeur = new SecurityConfig().passwordEncoder();

        String premier = encodeur.encode("Secret-2026!");
        String second = encodeur.encode("Secret-2026!");

        assertThat(premier).isNotEqualTo("Secret-2026!").startsWith("$2");
        assertThat(second).isNotEqualTo(premier);
        assertThat(encodeur.matches("Secret-2026!", premier)).isTrue();
        assertThat(encodeur.matches("Secret-2026!", second)).isTrue();
        assertThat(encodeur.matches("mauvais", premier)).isFalse();
    }
}
