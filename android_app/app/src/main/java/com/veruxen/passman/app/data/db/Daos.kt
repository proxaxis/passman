package com.veruxen.passman.app.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ServiceTypeDao {
    @Query("SELECT * FROM service_types ORDER BY alias")
    fun observeAll(): Flow<List<ServiceType>>

    @Insert
    suspend fun insert(serviceType: ServiceType): Long
}

@Dao
interface ServiceDao {
    @Query("SELECT * FROM services ORDER BY name")
    fun observeAll(): Flow<List<Service>>

    @Query("SELECT * FROM services WHERE service_type_id = :serviceTypeId ORDER BY name")
    fun observeByType(serviceTypeId: Long): Flow<List<Service>>

    @Query("SELECT * FROM services WHERE name LIKE '%' || :query || '%' ORDER BY name")
    fun searchByName(query: String): Flow<List<Service>>

    @Query("SELECT * FROM services WHERE sid = :sid")
    suspend fun findById(sid: Long): Service?

    @Insert
    suspend fun insert(service: Service): Long
}

@Dao
interface DataDao {
    @Query("SELECT * FROM data_groups WHERE gid IN (SELECT DISTINCT gid FROM data WHERE sid = :sid)")
    fun observeGroupsForService(sid: Long): Flow<List<DataGroup>>

    @Query("SELECT * FROM data WHERE sid = :sid ORDER BY gid, attribute")
    fun observeByService(sid: Long): Flow<List<DataItem>>

    @Query("SELECT * FROM data WHERE gid = :gid ORDER BY attribute")
    fun observeByGroup(gid: Long): Flow<List<DataItem>>

    @Insert
    suspend fun insert(item: DataItem): Long
}

@Dao
interface DataTagDao {
    @Query("SELECT * FROM data_tags WHERE gid = :gid")
    fun observeByGroup(gid: Long): Flow<List<DataTag>>
}
