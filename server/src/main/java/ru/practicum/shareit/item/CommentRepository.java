package ru.practicum.shareit.item;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.List;

public interface CommentRepository extends JpaRepository<Comment, Long> {
    @Query("select c from Comment c join fetch c.author "
            + "where c.item.id in ?1 order by c.created, c.id")
    List<Comment> findByItemIds(Collection<Long> itemIds);
}
