package com.example.avance_n2.services;

import java.io.IOException;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import javax.sql.DataSource;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.jdbc.datasource.init.ScriptUtils;
import org.springframework.stereotype.Service;

// Copias de seguridad (respaldos) de la base de datos.
// Genera un archivo .sql con los datos de todas las tablas, que luego se
// puede descargar o restaurar desde el panel del administrador.
@Service
public class RespaldoService {

    private static final DateTimeFormatter FORMATO_NOMBRE =
        DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss");
    private static final DateTimeFormatter FORMATO_FECHA =
        DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");
    private static final Pattern NOMBRE_VALIDO =
        Pattern.compile("respaldo_\\d{4}-\\d{2}-\\d{2}_\\d{2}-\\d{2}-\\d{2}\\.sql");
    private static final int FILAS_POR_INSERT = 200;

    public record Respaldo(String nombre, long bytes, LocalDateTime fecha) {
        public String getTamano() {
            return bytes < 1024 * 1024
                ? String.format("%.1f KB", bytes / 1024.0)
                : String.format("%.1f MB", bytes / (1024.0 * 1024.0));
        }
    }

    private final DataSource dataSource;
    private final Path carpeta;

    public RespaldoService(
            DataSource dataSource,
            @Value("${app.respaldos-dir:backups}") String carpeta) {
        this.dataSource = dataSource;
        this.carpeta = Path.of(carpeta).toAbsolutePath().normalize();
    }

    public List<Respaldo> listar() throws IOException {
        if (!Files.isDirectory(carpeta)) {
            return List.of();
        }
        try (Stream<Path> archivos = Files.list(carpeta)) {
            List<Respaldo> lista = new ArrayList<>();
            for (Path archivo : archivos.toList()) {
                String nombre = archivo.getFileName().toString();
                if (NOMBRE_VALIDO.matcher(nombre).matches()) {
                    lista.add(new Respaldo(nombre, Files.size(archivo),
                        LocalDateTime.parse(nombre.substring(9, 28), FORMATO_NOMBRE)));
                }
            }
            lista.sort(Comparator.comparing(Respaldo::fecha).reversed());
            return lista;
        }
    }

    /** Crea un nuevo respaldo y devuelve el nombre del archivo. */
    public String crear() throws IOException, SQLException {
        Files.createDirectories(carpeta);
        LocalDateTime ahora = LocalDateTime.now();
        String nombre = "respaldo_" + ahora.format(FORMATO_NOMBRE) + ".sql";
        Path destino = carpeta.resolve(nombre);

        try (Connection conexion = dataSource.getConnection();
             Writer salida = Files.newBufferedWriter(destino, StandardCharsets.UTF_8)) {
            boolean esMysql = conexion.getMetaData().getDatabaseProductName()
                .toLowerCase().contains("mysql");

            salida.write("-- Respaldo de la base de datos de Yuliana Calzados\n");
            salida.write("-- Fecha: " + ahora.format(FORMATO_FECHA) + "\n");
            salida.write("-- Para restaurarlo: panel del administrador > Respaldos > Restaurar\n\n");
            salida.write(esMysql ? "SET FOREIGN_KEY_CHECKS = 0;\n\n"
                                 : "SET REFERENTIAL_INTEGRITY FALSE;\n\n");

            for (String tabla : tablas(conexion)) {
                escribirTabla(conexion, tabla, esMysql, salida);
            }

            salida.write(esMysql ? "SET FOREIGN_KEY_CHECKS = 1;\n"
                                 : "SET REFERENTIAL_INTEGRITY TRUE;\n");
        } catch (IOException | SQLException | RuntimeException ex) {
            Files.deleteIfExists(destino);
            throw ex;
        }
        com.example.avance_n2.monitoreo.MetricasNegocio.contar(
            com.example.avance_n2.monitoreo.MetricasNegocio.RESPALDOS);
        return nombre;
    }

    public Path archivo(String nombre) {
        if (nombre == null || !NOMBRE_VALIDO.matcher(nombre).matches()) {
            throw new IllegalArgumentException("Nombre de respaldo no válido");
        }
        Path archivo = carpeta.resolve(nombre).normalize();
        if (!archivo.startsWith(carpeta) || !Files.isRegularFile(archivo)) {
            throw new IllegalArgumentException("El respaldo no existe");
        }
        return archivo;
    }

    /** Vuelve a cargar los datos de un respaldo. Si algo falla, no se cambia nada. */
    public void restaurar(String nombre) throws SQLException {
        Path archivo = archivo(nombre);
        try (Connection conexion = dataSource.getConnection()) {
            boolean autoCommit = conexion.getAutoCommit();
            conexion.setAutoCommit(false);
            try {
                ScriptUtils.executeSqlScript(conexion,
                    new org.springframework.core.io.support.EncodedResource(
                        new FileSystemResource(archivo), StandardCharsets.UTF_8));
                conexion.commit();
            } catch (RuntimeException ex) {
                conexion.rollback();
                reactivarClaves(conexion);
                throw ex;
            } finally {
                conexion.setAutoCommit(autoCommit);
            }
        }
    }

    /**
     * Borra los respaldos con más de {@code dias} días de antigüedad, pero
     * siempre conserva al menos los {@code minimo} más recientes.
     * @return cantidad de respaldos borrados
     */
    public int eliminarAntiguos(int dias, int minimo) throws IOException {
        List<Respaldo> respaldos = listar();
        LocalDateTime limite = LocalDateTime.now().minusDays(dias);
        int borrados = 0;
        for (int i = minimo; i < respaldos.size(); i++) {
            if (respaldos.get(i).fecha().isBefore(limite)) {
                Files.deleteIfExists(carpeta.resolve(respaldos.get(i).nombre()));
                borrados++;
            }
        }
        return borrados;
    }

    public void eliminar(String nombre) throws IOException {
        Files.delete(archivo(nombre));
    }

    private void reactivarClaves(Connection conexion) {
        try (Statement st = conexion.createStatement()) {
            boolean esMysql = conexion.getMetaData().getDatabaseProductName()
                .toLowerCase().contains("mysql");
            st.execute(esMysql ? "SET FOREIGN_KEY_CHECKS = 1"
                               : "SET REFERENTIAL_INTEGRITY TRUE");
        } catch (SQLException ignorada) {
            // la conexión vuelve al pool; no hay más que hacer
        }
    }

    private List<String> tablas(Connection conexion) throws SQLException {
        DatabaseMetaData meta = conexion.getMetaData();
        List<String> tablas = new ArrayList<>();
        try (ResultSet rs = meta.getTables(conexion.getCatalog(), conexion.getSchema(),
                "%", new String[] {"TABLE"})) {
            while (rs.next()) {
                tablas.add(rs.getString("TABLE_NAME"));
            }
        }
        tablas.sort(String.CASE_INSENSITIVE_ORDER);
        return tablas;
    }

    private void escribirTabla(Connection conexion, String tabla, boolean esMysql, Writer salida)
            throws SQLException, IOException {
        String nombreTabla = "`" + tabla.replace("`", "``") + "`";
        salida.write("-- Tabla " + tabla + "\n");
        salida.write("DELETE FROM " + nombreTabla + ";\n");

        try (Statement st = conexion.createStatement();
             ResultSet rs = st.executeQuery("SELECT * FROM " + nombreTabla)) {
            ResultSetMetaData meta = rs.getMetaData();
            int columnas = meta.getColumnCount();
            StringBuilder cabecera = new StringBuilder("INSERT INTO ")
                .append(nombreTabla).append(" (");
            for (int c = 1; c <= columnas; c++) {
                cabecera.append(c > 1 ? ", " : "")
                    .append('`').append(meta.getColumnName(c).replace("`", "``")).append('`');
            }
            cabecera.append(") VALUES\n");

            int enBloque = 0;
            while (rs.next()) {
                salida.write(enBloque == 0 ? cabecera.toString() : ",\n");
                salida.write("(");
                for (int c = 1; c <= columnas; c++) {
                    salida.write((c > 1 ? ", " : "") + valor(rs, c, meta.getColumnType(c), esMysql));
                }
                salida.write(")");
                if (++enBloque == FILAS_POR_INSERT) {
                    salida.write(";\n");
                    enBloque = 0;
                }
            }
            if (enBloque > 0) {
                salida.write(";\n");
            }
        }
        salida.write("\n");
    }

    private String valor(ResultSet rs, int c, int tipo, boolean esMysql) throws SQLException {
        Object valor = rs.getObject(c);
        if (valor == null) {
            return "NULL";
        }
        switch (tipo) {
            case Types.BIT, Types.BOOLEAN:
                boolean b = rs.getBoolean(c);
                return esMysql ? (b ? "1" : "0") : (b ? "TRUE" : "FALSE");
            case Types.TINYINT, Types.SMALLINT, Types.INTEGER, Types.BIGINT,
                 Types.DECIMAL, Types.NUMERIC, Types.FLOAT, Types.REAL, Types.DOUBLE:
                return valor.toString();
            case Types.BINARY, Types.VARBINARY, Types.LONGVARBINARY, Types.BLOB:
                return "X'" + HexFormat.of().formatHex(rs.getBytes(c)) + "'";
            default:
                String texto = rs.getString(c);
                if (esMysql) {
                    texto = texto.replace("\\", "\\\\");
                }
                return "'" + texto.replace("'", "''") + "'";
        }
    }
}
