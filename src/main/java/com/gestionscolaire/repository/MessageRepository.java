package com.gestionscolaire.repository;

import com.gestionscolaire.entity.Message;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MessageRepository extends JpaRepository<Message, Long> {
}
