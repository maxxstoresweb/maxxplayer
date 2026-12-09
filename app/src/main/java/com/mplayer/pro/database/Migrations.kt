package com.mplayer.pro.database

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * B4a (2026-09-04): migration 11→12 — Smart Catalog Global, fundação multi-servidor.
 *
 * O que faz:
 *  1. Cria `servers` e semeia o servidor legado (id=1, credenciais sincronizadas
 *     por XtreamRepository.initialize() na primeira execução pós-migration).
 *  2. Reconstrói `vod_content` com PK (stream_id, stream_type, server_id).
 *  3. Reconstrói `categories` com PK (category_id, server_id).
 *
 * Preserva 100% das linhas existentes atribuindo server_id=1.
 * Nenhuma outra tabela é tocada (favorites, playback_history, platform_cache,
 * tmdb_cache, profiles, user_lists, downloads permanecem intactas).
 *
 * Ordem/NULL/default das colunas casam com as entities Kotlin v12
 * (Room valida o schema pós-migration).
 */
object Migrations {

    /**
     * B4c (2026-09-04): migration 10→11 — ciclo v10 (CHANGELOG 2026-09-03):
     * adiciona user_lists, user_list_items e downloads. Puramente aditiva:
     * nenhuma tabela existente é tocada. Colunas/defaults casam com as
     * entities Kotlin v11 (Room valida o schema pós-migration; estas três
     * tabelas não foram alteradas em 11→12 nem 12→13, logo o schema 13.json
     * é a definição exata também para v11).
     */
    val MIGRATION_10_11 = object : Migration(10, 11) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `user_lists` (
                    `id` TEXT NOT NULL,
                    `name` TEXT NOT NULL,
                    `platformId` TEXT NOT NULL,
                    `createdAt` INTEGER NOT NULL,
                    PRIMARY KEY(`id`)
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `user_list_items` (
                    `listId` TEXT NOT NULL,
                    `itemId` TEXT NOT NULL,
                    `title` TEXT NOT NULL,
                    `posterUrl` TEXT,
                    `type` TEXT NOT NULL,
                    `addedAt` INTEGER NOT NULL,
                    PRIMARY KEY(`listId`, `itemId`)
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `downloads` (
                    `itemId` TEXT NOT NULL,
                    `platformId` TEXT NOT NULL,
                    `title` TEXT NOT NULL,
                    `posterUrl` TEXT,
                    `type` TEXT NOT NULL,
                    `streamUrl` TEXT NOT NULL,
                    `fileName` TEXT NOT NULL,
                    `totalBytes` INTEGER NOT NULL,
                    `downloadedBytes` INTEGER NOT NULL,
                    `state` TEXT NOT NULL,
                    `createdAt` INTEGER NOT NULL,
                    `updatedAt` INTEGER NOT NULL,
                    PRIMARY KEY(`itemId`)
                )
                """.trimIndent()
            )
        }
    }

    val MIGRATION_11_12 = object : Migration(11, 12) {
        override fun migrate(db: SupportSQLiteDatabase) {
            // 1) servers
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `servers` (
                    `server_id` INTEGER PRIMARY KEY AUTOINCREMENT NOT_NULL,
                    `base_url` TEXT NOT NULL,
                    `username` TEXT NOT NULL,
                    `password` TEXT NOT NULL,
                    `label` TEXT,
                    `status` TEXT NOT NULL DEFAULT 'unknown',
                    `last_sync_at` INTEGER NOT NULL DEFAULT 0,
                    `is_active` INTEGER NOT NULL DEFAULT 0
                )
                """.trimIndent()
            )
            // Servidor legado sempre existe; initialize() preenche as credenciais reais.
            db.execSQL(
                """
                INSERT OR IGNORE INTO `servers`
                    (`server_id`,`base_url`,`username`,`password`,`label`,`status`,`last_sync_at`,`is_active`)
                VALUES (1,'','','','Servidor atual','unknown',0,1)
                """.trimIndent()
            )

            // 2) vod_content — nova PK com server_id
            db.execSQL(
                """
                CREATE TABLE `vod_content_new` (
                    `stream_id` INTEGER NOT NULL,
                    `name` TEXT NOT NULL,
                    `stream_icon` TEXT,
                    `cover` TEXT,
                    `category_id` TEXT NOT NULL,
                    `stream_type` TEXT NOT NULL,
                    `container_extension` TEXT,
                    `rating` TEXT,
                    `year` TEXT,
                    `backdrop_url` TEXT,
                    `logo_url` TEXT,
                    `overview` TEXT,
                    `cached_at` INTEGER NOT NULL,
                    `server_id` INTEGER NOT NULL DEFAULT 1,
                    PRIMARY KEY(`stream_id`, `stream_type`, `server_id`)
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                INSERT INTO `vod_content_new`
                    (`stream_id`,`name`,`stream_icon`,`cover`,`category_id`,`stream_type`,
                     `container_extension`,`rating`,`year`,`backdrop_url`,`logo_url`,`overview`,
                     `cached_at`,`server_id`)
                SELECT `stream_id`,`name`,`stream_icon`,`cover`,`category_id`,`stream_type`,
                       `container_extension`,`rating`,`year`,`backdrop_url`,`logo_url`,`overview`,
                       `cached_at`, 1
                FROM `vod_content`
                """.trimIndent()
            )
            db.execSQL("DROP TABLE `vod_content`")
            db.execSQL("ALTER TABLE `vod_content_new` RENAME TO `vod_content`")

            // 3) categories — nova PK composta com server_id
            db.execSQL(
                """
                CREATE TABLE `categories_new` (
                    `category_id` TEXT NOT NULL,
                    `category_name` TEXT NOT NULL,
                    `parent_id` INTEGER NOT NULL,
                    `type` TEXT NOT NULL,
                    `server_id` INTEGER NOT NULL DEFAULT 1,
                    PRIMARY KEY(`category_id`, `server_id`)
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                INSERT INTO `categories_new`
                    (`category_id`,`category_name`,`parent_id`,`type`,`server_id`)
                SELECT `category_id`,`category_name`,`parent_id`,`type`, 1
                FROM `categories`
                """.trimIndent()
            )
            db.execSQL("DROP TABLE `categories`")
            db.execSQL("ALTER TABLE `categories_new` RENAME TO `categories`")
        }
    }


    /**
     * B4b (2026-09-04): migration 12→13 — Smart Catalog Global.
     * Cria content_work (obra canônica) e content_source (fonte por servidor/stream).
     * Puramente aditiva: nenhuma tabela existente é tocada.
     */
    val MIGRATION_12_13 = object : Migration(12, 13) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `content_work` (
                    `work_id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `canonical_key` TEXT NOT NULL,
                    `tmdb_id` INTEGER,
                    `title` TEXT NOT NULL,
                    `normalized_title` TEXT NOT NULL,
                    `original_title` TEXT,
                    `year` TEXT,
                    `content_type` TEXT NOT NULL,
                    `poster_url` TEXT,
                    `backdrop_url` TEXT,
                    `logo_url` TEXT,
                    `overview` TEXT,
                    `rating` TEXT,
                    `match_state` TEXT NOT NULL,
                    `created_at` INTEGER NOT NULL,
                    `updated_at` INTEGER NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_content_work_canonical_key` ON `content_work` (`canonical_key`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_content_work_tmdb_id` ON `content_work` (`tmdb_id`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_content_work_normalized_title_year_content_type` ON `content_work` (`normalized_title`, `year`, `content_type`)")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `content_source` (
                    `server_id` INTEGER NOT NULL,
                    `stream_id` INTEGER NOT NULL,
                    `stream_type` TEXT NOT NULL,
                    `work_id` INTEGER NOT NULL,
                    `raw_name` TEXT NOT NULL,
                    `category_id` TEXT,
                    `category_name` TEXT,
                    `quality_label` TEXT,
                    `resolution` TEXT,
                    `hdr_type` TEXT,
                    `audio_label` TEXT,
                    `container_extension` TEXT,
                    `status` TEXT NOT NULL,
                    `created_at` INTEGER NOT NULL,
                    `updated_at` INTEGER NOT NULL,
                    PRIMARY KEY(`server_id`, `stream_id`, `stream_type`)
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_content_source_work_id` ON `content_source` (`work_id`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_content_source_server_id` ON `content_source` (`server_id`)")
        }
    }

    /**
     * B5a (2026-09-06): DIMENSÕES MULTIDIMENSIONAIS GLOBAIS sobre content_work.
     *
     * ADITIVO — apenas ADD COLUMN (todas nullable) + índices. Nenhuma tabela
     * recriada, nenhum dado tocado. Preserva favorites/history/platform_cache/
     * content_work/content_source. Seguro para destrutivo (não há mais).
     *
     * As colunas ficam NULL até o subbloco B5b (classificação local) preenchê-las.
     */
    val MIGRATION_13_14 = object : Migration(13, 14) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE `content_work` ADD COLUMN `platform_id` TEXT")
            db.execSQL("ALTER TABLE `content_work` ADD COLUMN `platform_source` TEXT")
            db.execSQL("ALTER TABLE `content_work` ADD COLUMN `audience` TEXT")
            db.execSQL("ALTER TABLE `content_work` ADD COLUMN `age_rating` TEXT")
            db.execSQL("ALTER TABLE `content_work` ADD COLUMN `age_rating_region` TEXT")
            db.execSQL("ALTER TABLE `content_work` ADD COLUMN `age_rating_source` TEXT")
            db.execSQL("ALTER TABLE `content_work` ADD COLUMN `age_rating_confidence` TEXT")
            db.execSQL("ALTER TABLE `content_work` ADD COLUMN `genres` TEXT")
            db.execSQL("ALTER TABLE `content_work` ADD COLUMN `is_kids` INTEGER")
            db.execSQL("ALTER TABLE `content_work` ADD COLUMN `kids_source` TEXT")
            db.execSQL("ALTER TABLE `content_work` ADD COLUMN `kids_confidence` TEXT")
            db.execSQL("ALTER TABLE `content_work` ADD COLUMN `is_anime` INTEGER")
            db.execSQL("ALTER TABLE `content_work` ADD COLUMN `anime_source` TEXT")
            db.execSQL("ALTER TABLE `content_work` ADD COLUMN `anime_confidence` TEXT")
            db.execSQL("ALTER TABLE `content_work` ADD COLUMN `classification_score` REAL")
            db.execSQL("ALTER TABLE `content_work` ADD COLUMN `classified_at` INTEGER")

            db.execSQL("CREATE INDEX IF NOT EXISTS `index_content_work_is_kids` ON `content_work` (`is_kids`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_content_work_is_anime` ON `content_work` (`is_anime`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_content_work_audience` ON `content_work` (`audience`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_content_work_age_rating` ON `content_work` (`age_rating`)")
        }
    }

    /**
     * ADENDO (2026-09-07): DIMENSÃO ADULT (MAXXRED priority).
     * ADITIVO — ADD COLUMN nullable. Nada é recriado.
     *
     * Observação Room: índices criados pela migration precisam existir também no
     * @Entity/schema exportado. Como `is_adult` não está indexado no Entity v15,
     * esta migration NÃO cria `index_content_work_is_adult`.
     */
    val MIGRATION_14_15 = object : Migration(14, 15) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE `content_work` ADD COLUMN `is_adult` INTEGER")
            db.execSQL("ALTER TABLE `content_work` ADD COLUMN `adult_source` TEXT")
            db.execSQL("ALTER TABLE `content_work` ADD COLUMN `adult_confidence` TEXT")
        }
    }

    /**
     * MS1 (2026-10-01): multi-servidor — `servers` ganha rastreabilidade do painel
     * (panel_server_id) e prioridade de ingestão. PK local NÃO muda; nenhuma outra
     * tabela é tocada. Preserva 100% das linhas existentes.
     */
    val MIGRATION_15_16 = object : Migration(15, 16) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE `servers` ADD COLUMN `panel_server_id` INTEGER")
            db.execSQL("ALTER TABLE `servers` ADD COLUMN `priority` INTEGER NOT NULL DEFAULT 100")
        }
    }

    /**
     * JOGOS DO DIA / ESCUDOS (2026-10-02; R7 2026-10-04): Cache persistente de escudos de times.
     *
     * Cria tabela `team_logos` para cache positivo e negative cache.
     * Chave primária = normalizedKey (ex: "flamengo", "gremio").
     * Suporta: cache positivo (logoUrl), negative cache (NOT_FOUND com TTL).
     *
     * R7: SQL alinhado EXATAMENTE ao createSql canônico do schema 17 (KSP /
     * AppDatabase_Impl) — colunas camelCase (nomes de campo da TeamLogoEntity,
     * sem @ColumnInfo), PRIMARY KEY(`normalizedKey`), SEM índices e SEM defaults
     * (o schema 17 não declara nenhum). A versão anterior usava snake_case +
     * 3 índices + 3 defaults e seria rejeitada pela validateMigration do Room.
     */
    val MIGRATION_16_17 = object : Migration(16, 17) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `team_logos` (
                    `normalizedKey` TEXT NOT NULL,
                    `canonicalName` TEXT NOT NULL,
                    `teamId` INTEGER,
                    `logoUrl` TEXT,
                    `provider` TEXT NOT NULL,
                    `status` TEXT NOT NULL,
                    `resolvedAt` INTEGER NOT NULL,
                    `negativeCacheUntil` INTEGER NOT NULL,
                    PRIMARY KEY(`normalizedKey`)
                )
                """.trimIndent()
            )
        }
    }

    val MIGRATION_17_18 = object : Migration(17, 18) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `title_alias` (
                    `normalized_title` TEXT NOT NULL,
                    `year` INTEGER NOT NULL,
                    `content_type` TEXT NOT NULL,
                    `tmdb_id` INTEGER NOT NULL,
                    `created_at` INTEGER NOT NULL,
                    PRIMARY KEY(`normalized_title`, `year`, `content_type`)
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_title_alias_tmdb_id_content_type` ON `title_alias` (`tmdb_id`, `content_type`)")
        }
    }

    /**
     * Migration 18→19: Search History for global search feature.
     * Adds `search_history` table with composite PK (account_id, profile_id, query)
     * and index for MRU ordering by profile.
     */
    val MIGRATION_18_19 = object : Migration(18, 19) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `search_history` (
                    `account_id` TEXT NOT NULL,
                    `profile_id` TEXT NOT NULL,
                    `query` TEXT NOT NULL,
                    `timestamp` INTEGER NOT NULL,
                    `platform_id` TEXT,
                    PRIMARY KEY(`account_id`, `profile_id`, `query`)
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `idx_search_history_profile_ts` ON `search_history` (`profile_id`, `timestamp` DESC)")
        }
    }

    /**
     * Migration 19→20: Multi-Profile Favorites (Cenário 1 — Somente Favoritos).
     * 1. Preserva favoritos legados em `legacy_favorites` para quarentena sem forçar Perfil 1 (resguardando Kids).
     * 2. Recria `favorites` com PRIMARY KEY(`profile_id`, `canonical_key`).
     * 3. Cria índices para performance de busca por perfil e chave canônica.
     * 4. Mantém `playback_history` e ExoPlayer 100% intocados.
     */
    val MIGRATION_19_20 = object : Migration(19, 20) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `legacy_favorites` (
                    `id` TEXT NOT NULL,
                    `title` TEXT NOT NULL,
                    `posterUrl` TEXT,
                    `type` TEXT NOT NULL,
                    `addedAt` INTEGER NOT NULL,
                    PRIMARY KEY(`id`)
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                INSERT OR IGNORE INTO `legacy_favorites` (`id`, `title`, `posterUrl`, `type`, `addedAt`)
                SELECT `id`, `title`, `posterUrl`, `type`, `addedAt` FROM `favorites`
                """.trimIndent()
            )
            db.execSQL("DROP TABLE IF EXISTS `favorites`")
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `favorites` (
                    `profile_id` INTEGER NOT NULL,
                    `canonical_key` TEXT NOT NULL,
                    `id` TEXT NOT NULL,
                    `title` TEXT NOT NULL,
                    `posterUrl` TEXT,
                    `backdropUrl` TEXT,
                    `type` TEXT NOT NULL,
                    `tmdbId` INTEGER,
                    `streamId` INTEGER,
                    `serverId` INTEGER,
                    `addedAt` INTEGER NOT NULL,
                    PRIMARY KEY(`profile_id`, `canonical_key`)
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_favorites_profile_id_addedAt` ON `favorites` (`profile_id`, `addedAt`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_favorites_canonical_key` ON `favorites` (`canonical_key`)")
        }
    }
}
