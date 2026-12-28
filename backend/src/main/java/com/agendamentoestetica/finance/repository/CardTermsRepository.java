package com.agendamentoestetica.finance.repository;

import com.agendamentoestetica.finance.entity.CardTerms;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CardTermsRepository extends JpaRepository<CardTerms, UUID> {}
