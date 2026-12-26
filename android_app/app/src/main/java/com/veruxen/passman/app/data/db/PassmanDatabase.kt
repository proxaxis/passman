package com.veruxen.passman.app.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory
import java.io.File

@Database(
    entities = [
        ServiceType::class,
        Service::class,
        DataGroup::class,
        DataItem::class,
        DataTag::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class PassmanDatabase : RoomDatabase() {
    abstract fun serviceTypeDao(): ServiceTypeDao
    abstract fun serviceDao(): ServiceDao
    abstract fun dataDao(): DataDao
    abstract fun dataTagDao(): DataTagDao

    companion object {
        /**
         * SQLCipher で暗号化された DB ファイルを開く.
         *
         * Drive から取得した既存ファイル (myacc.db3 由来スキーマ) は
         * PRAGMA user_version が 0 の場合があるため、初回オープン前に
         * `user_version = 1` を設定する移行処理を噛ませること.
         * destructive migration は絶対に指定しない (実データを失う).
         */
        fun open(
            context: Context,
            dbFile: File,
            passphrase: ByteArray,
        ): PassmanDatabase {
            return Room.databaseBuilder(context, PassmanDatabase::class.java, dbFile.absolutePath)
                .openHelperFactory(SupportOpenHelperFactory(passphrase.copyOf()))
                .build()
        }
    }
}
