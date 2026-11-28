package uz.sellerbot.user;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserRepository extends JpaRepository<UserEntity, Long> {

    /**
     * Insert or update in one statement, so two requests at the same time
     * (the mini app often sends several on open) cannot both try to insert.
     * Language is only set on insert.
     */
    @Modifying
    @Query(value = """
            INSERT INTO users (telegram_id, first_name, username, language)
            VALUES (:id, :firstName, :username, :language)
            ON CONFLICT (telegram_id) DO UPDATE
               SET first_name = EXCLUDED.first_name, username = EXCLUDED.username
             WHERE users.first_name IS DISTINCT FROM EXCLUDED.first_name
                OR users.username IS DISTINCT FROM EXCLUDED.username
            """, nativeQuery = true)
    void upsert(@Param("id") long id, @Param("firstName") String firstName,
                @Param("username") String username, @Param("language") String language);
}
