package com.olusegunlight.reconciliation.statement.batch;

import com.olusegunlight.reconciliation.statement.parser.CsvStatementParser;
import org.springframework.batch.core.configuration.annotation.StepScope;
import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.job.parameters.JobParameters;
import org.springframework.batch.core.job.parameters.JobParametersBuilder;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.Step;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.infrastructure.item.database.JdbcBatchItemWriter;
import org.springframework.batch.infrastructure.item.database.builder.JdbcBatchItemWriterBuilder;
import org.springframework.batch.infrastructure.item.file.FlatFileItemReader;
import org.springframework.batch.infrastructure.item.file.builder.FlatFileItemReaderBuilder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.FileSystemResource;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.transaction.PlatformTransactionManager;

import javax.sql.DataSource;
import java.nio.file.Path;
import java.util.UUID;

@Configuration
@EnableConfigurationProperties(ImportProperties.class)
public class StatementImportJobConfig {

    public static final String JOB_NAME = "statementImport";
    public static final String STATEMENT_ID = "statementId";
    public static final String FILE = "file";

    public static JobParameters parametersFor(UUID statementId, Path file) {
        return new JobParametersBuilder()
                .addString(STATEMENT_ID, statementId.toString())
                .addString(FILE, file.toString(), false)
                .toJobParameters();
    }

    public static JobParameters identifyingParametersFor(UUID statementId) {
        return new JobParametersBuilder()
                .addString(STATEMENT_ID, statementId.toString())
                .toJobParameters();
    }

    private static final String INSERT_LINE = """
            INSERT INTO statement_lines
                (id, statement_id, line_number, bank_line_id, value_date, amount_minor, currency, flow, reference,
                 narration)
            VALUES (:id, :statementId, :lineNumber, :bankLineId, :valueDate, :amountMinor, :currency, :flow,
                    :reference, :narration)
            """;

    @Bean
    Job statementImportJob(JobRepository jobRepository, Step importLines, StatementImportListener listener) {
        return new JobBuilder(JOB_NAME, jobRepository)
                .listener(listener)
                .start(importLines)
                .build();
    }

    @Bean
    Step importLines(JobRepository jobRepository, PlatformTransactionManager transactionManager,
                     FlatFileItemReader<CsvRow> statementFileReader,
                     JdbcBatchItemWriter<StatementLineRow> statementLineWriter, ImportProperties properties) {
        return new StepBuilder("importLines", jobRepository)
                .<CsvRow, StatementLineRow>chunk(properties.chunkSize())
                .transactionManager(transactionManager)
                .reader(statementFileReader)
                .processor(new CsvRowProcessor())
                .writer(statementLineWriter)
                .build();
    }

    @Bean
    @StepScope
    FlatFileItemReader<CsvRow> statementFileReader(@Value("#{jobParameters['file']}") String file) {
        return new FlatFileItemReaderBuilder<CsvRow>()
                .name("statementFileReader")
                .resource(new FileSystemResource(file))
                .linesToSkip(1)
                .skippedLinesCallback(StatementImportJobConfig::checkHeader)
                .lineMapper(new CsvRowLineMapper())
                .build();
    }

    @Bean
    @StepScope
    JdbcBatchItemWriter<StatementLineRow> statementLineWriter(
            DataSource dataSource, @Value("#{jobParameters['statementId']}") String statementId) {
        UUID statement = UUID.fromString(statementId);
        return new JdbcBatchItemWriterBuilder<StatementLineRow>()
                .dataSource(dataSource)
                .sql(INSERT_LINE)
                .itemSqlParameterSourceProvider(row -> new MapSqlParameterSource()
                        .addValue("id", UUID.randomUUID())
                        .addValue("statementId", statement)
                        .addValue("lineNumber", row.lineNumber())
                        .addValue("bankLineId", row.line().id())
                        .addValue("valueDate", row.line().valueDate())
                        .addValue("amountMinor", row.line().amount().minor())
                        .addValue("currency", row.line().amount().currency())
                        .addValue("flow", row.line().flow().name())
                        .addValue("reference", row.line().reference())
                        .addValue("narration", row.line().narration()))
                .build();
    }

    private static void checkHeader(String header) {
        String expected = String.join(",", CsvStatementParser.COLUMNS);
        if (!header.trim().toLowerCase().equals(expected)) {
            throw new InvalidStatementLineException(1, "Expected columns " + expected + " but found " + header);
        }
    }
}
