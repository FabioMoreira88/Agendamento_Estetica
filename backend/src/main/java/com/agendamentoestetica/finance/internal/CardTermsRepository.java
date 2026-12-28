package com.agendamentoestetica.finance.internal;


import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

interface CardTermsRepository extends JpaRepository<CardTerms, UUID> {}
