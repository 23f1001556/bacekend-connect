package com.connect.myapp.domain.Admin.repository;

import com.connect.myapp.domain.Admin.entity.SystemActivity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;

@Repository
public interface SystemActivityRepository extends JpaRepository<SystemActivity, Long> {

    @Query("SELECT s.path as path, COUNT(s) as count FROM SystemActivity s GROUP BY s.path")
    List<Map<String, Object>> countByPath();

    @Query(value = "SELECT TO_CHAR(timestamp, 'Month') as month, COUNT(*) as count FROM system_activities GROUP BY month", nativeQuery = true)
    List<Map<String, Object>> countByMonth();

    @Query(value = "SELECT TO_CHAR(timestamp, 'HH24:00') as hour, COUNT(*) as count FROM system_activities GROUP BY hour ORDER BY hour", nativeQuery = true)
    List<Map<String, Object>> countByHour();

    @Query(value = "SELECT TO_CHAR(timestamp, 'Dy') as day, TO_CHAR(timestamp, 'HH24') as hour, COUNT(*) as count FROM system_activities GROUP BY day, hour", nativeQuery = true)
    List<Map<String, Object>> countByDayAndHour();
}
