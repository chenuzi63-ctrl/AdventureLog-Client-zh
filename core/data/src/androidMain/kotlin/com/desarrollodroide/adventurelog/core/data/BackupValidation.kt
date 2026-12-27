package com.desarrollodroide.adventurelog.core.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import com.desarrollodroide.adventurelog.core.data.local.LocalAmapConfigRepository
import com.desarrollodroide.adventurelog.core.database.AdventureLogLocalDatabase
import com.desarrollodroide.adventurelog.core.database.LOCAL_DATABASE_NAME
import java.io.File

fun recoverLocalBackup(context: Context) {
    val files = context.filesDir
    RestoreJournal(context.getDatabasePath(LOCAL_DATABASE_NAME), files)
        .recover(::validateSnapshot)
    files.resolve("restore-work").deleteRecursively()
}

internal fun validateSnapshot(file: File, root: File) {
    SQLiteDatabase.openDatabase(file.path, null, SQLiteDatabase.OPEN_READONLY).use { db ->
        validateBackupContent(root) { sql, accept ->
            db.rawQuery(sql, null).use { cursor ->
                while (cursor.moveToNext()) accept(checkNotNull(cursor.getString(0)))
            }
        }
    }
}

// SQLDelight SELECT * queries depend on column order.
private val schema = mapOf(
    "china_trip_ext" to "collection_id,high_speed_rail_json,scenic_spots_json,highway_json,extra_json,updated_at",
    "footprint_checkins" to "id,location_id,province_code,city_code,district_code,adcode,scenic_id,rail_id,highway_id,checked_at,source",
    "budgets" to "id,collection_id,total_amount,currency,notes,updated_at",
    "expenses" to "id,budget_id,collection_id,category,title,amount,currency,spent_at,notes",
    "local_meta" to "key,value",
    "media_attachments" to "id,owner_type,owner_id,media_type,rel_path,mime_type,size_bytes,is_primary,sort_order,created_at",
    "categories" to "id,name,display_name,icon,is_builtin,created_at",
    "locations" to "id,name,description,category_id,latitude,longitude,address,country_code,region_code,adcode,rating,is_visited,is_favorite,created_at,updated_at",
    "visits" to "id,location_id,start_date,end_date,timezone,notes,created_at,updated_at",
    "trails" to "id,location_id,name,description,distance_meters,elevation_gain,gpx_rel_path,created_at",
    "checklists" to "id,collection_id,name,date,created_at",
    "checklist_items" to "id,checklist_id,name,is_checked,sort_order",
    "notes" to "id,collection_id,name,content,date,created_at,updated_at",
    "lodging" to "id,collection_id,name,type,check_in,check_out,address,latitude,longitude,reservation_number,price,currency,notes,created_at",
    "transportation" to "id,collection_id,type,name,from_location,to_location,departure_time,arrival_time,origin_lat,origin_lng,dest_lat,dest_lng,flight_or_train_no,price,currency,notes,created_at",
    "collections" to "id,name,description,start_date,end_date,cover_rel_path,is_archived,created_at,updated_at",
    "collection_locations" to "collection_id,location_id,sort_order,added_at",
    "itinerary_items" to "id,collection_id,day_date,sort_order,item_type,object_id,title,notes,start_time,end_time",
)

internal fun validateBackupContent(root: File, query: (String, (String) -> Unit) -> Unit) {
    fun rows(sql: String) = buildList<String> { query(sql) { add(it) } }
    require(rows("PRAGMA integrity_check") == listOf("ok"))
    require(rows("PRAGMA user_version") == listOf(AdventureLogLocalDatabase.Schema.version.toString()))
    query("PRAGMA foreign_key_check") { error("备份存在无效外键") }
    val tables = rows("SELECT name FROM sqlite_master WHERE type='table'").toSet()
    for ((table, columns) in schema) {
        require(table in tables)
        require(rows("SELECT name FROM pragma_table_info('$table') ORDER BY cid").joinToString(",") == columns)
    }
    val key = LocalAmapConfigRepository.AMAP_WEB_SERVICE_KEY
    query("SELECT key FROM local_meta WHERE key='$key'") { error("备份包含旧版私人配置") }
    val storage = LocalMediaStorage(root)
    for (source in listOf(
        "rel_path FROM media_attachments",
        "gpx_rel_path FROM trails WHERE gpx_rel_path IS NOT NULL",
        "cover_rel_path FROM collections WHERE cover_rel_path IS NOT NULL",
    )) {
        query("SELECT $source") { require(storage.resolve(it).isFile) { "备份缺少媒体文件" } }
    }
}
