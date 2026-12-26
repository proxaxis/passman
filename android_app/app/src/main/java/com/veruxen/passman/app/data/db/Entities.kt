package com.veruxen.passman.app.data.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "service_types",
    indices = [Index(value = ["alias"], unique = true)],
)
data class ServiceType(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "service_type_id")
    val serviceTypeId: Long = 0,
    @ColumnInfo(name = "alias") val alias: String,
    @ColumnInfo(name = "summary") val summary: String,
)

@Entity(
    tableName = "services",
    foreignKeys = [
        ForeignKey(
            entity = ServiceType::class,
            parentColumns = ["service_type_id"],
            childColumns = ["service_type_id"],
        ),
    ],
    indices = [
        Index("service_type_id"),
        Index(value = ["name"], unique = true),
    ],
)
data class Service(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "sid") val sid: Long = 0,
    @ColumnInfo(name = "service_type_id") val serviceTypeId: Long,
    @ColumnInfo(name = "name") val name: String,
    @ColumnInfo(name = "summary") val summary: String,
    @ColumnInfo(name = "website") val website: String,
)

@Entity(tableName = "data_groups")
data class DataGroup(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "gid") val gid: Long = 0,
    @ColumnInfo(name = "summary") val summary: String,
)

@Entity(
    tableName = "data",
    foreignKeys = [
        ForeignKey(
            entity = Service::class,
            parentColumns = ["sid"],
            childColumns = ["sid"],
            onDelete = ForeignKey.CASCADE,
            onUpdate = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = DataGroup::class,
            parentColumns = ["gid"],
            childColumns = ["gid"],
            onDelete = ForeignKey.CASCADE,
            onUpdate = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index("sid"),
        Index("gid"),
        Index(value = ["sid", "gid", "attribute"], unique = true),
    ],
)
data class DataItem(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "did") val did: Long = 0,
    @ColumnInfo(name = "sid") val sid: Long,
    @ColumnInfo(name = "gid") val gid: Long,
    @ColumnInfo(name = "attribute") val attribute: String,
    @ColumnInfo(name = "value") val value: String,
    @ColumnInfo(name = "summary") val summary: String,
)

@Entity(
    tableName = "data_tags",
    foreignKeys = [
        ForeignKey(
            entity = DataGroup::class,
            parentColumns = ["gid"],
            childColumns = ["gid"],
            onDelete = ForeignKey.CASCADE,
            onUpdate = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index("gid"),
        Index(value = ["gid", "value"], unique = true),
    ],
)
data class DataTag(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "tid") val tid: Long = 0,
    @ColumnInfo(name = "gid") val gid: Long,
    @ColumnInfo(name = "value") val value: String,
)
