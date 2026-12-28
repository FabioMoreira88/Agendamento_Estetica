package com.agendamentoestetica.finance.repository;

import com.agendamentoestetica.finance.entity.ExpenseCategory;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface ExpenseCategoryRepository extends JpaRepository<ExpenseCategory, UUID> {

    /** Ignora maiúsculas e minúsculas. */
    @Query(value = "SELECT * FROM expense_category WHERE name = CAST(:name AS citext)", nativeQuery = true)
    Optional<ExpenseCategory> findByCitextName(String name);

    List<ExpenseCategory> findAllByOrderByName();
}
