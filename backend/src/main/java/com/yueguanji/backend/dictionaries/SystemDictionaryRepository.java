package com.yueguanji.backend.dictionaries;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SystemDictionaryRepository extends JpaRepository<SystemDictionary, String> {
    Optional<SystemDictionary> findByCodeIgnoreCase(String code);

    @EntityGraph(attributePaths = "items")
    @Query("select dictionary from SystemDictionary dictionary order by dictionary.code asc")
    List<SystemDictionary> findAllWithItems();

    @EntityGraph(attributePaths = "items")
    @Query("select dictionary from SystemDictionary dictionary where dictionary.id = :id")
    Optional<SystemDictionary> findWithItemsById(@Param("id") String id);
}
