package androidx.room; public @interface Entity { String tableName() default ""; ForeignKey[] foreignKeys() default {}; Index[] indices() default {}; String[] primaryKeys() default {}; }
