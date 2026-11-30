package reeltunes;

import java.math.BigDecimal;
import java.time.LocalDate;

// One row of the production table. 
public class Production {

    public static final String[] STATUSES = {
        "pre-production", "filming", "post-production", "completed"
    };

    private String productionCode;
    private String movieTitle;
    private String genre;
    private String director;
    private String producer;
    private BigDecimal budget;
    private LocalDate startDate;
    private LocalDate targetWrapDate;
    private String status;

    public Production(String productionCode, String movieTitle, String genre,
                      String director, String producer, BigDecimal budget,
                      LocalDate startDate, LocalDate targetWrapDate, String status) {
        this.productionCode = productionCode;
        this.movieTitle = movieTitle;
        this.genre = genre;
        this.director = director;
        this.producer = producer;
        this.budget = budget;
        this.startDate = startDate;
        this.targetWrapDate = targetWrapDate;
        this.status = status;
    }

    public String getProductionCode() { return productionCode; }
    public String getMovieTitle() { return movieTitle; }
    public String getGenre() { return genre; }
    public String getDirector() { return director; }
    public String getProducer() { return producer; }
    public BigDecimal getBudget() { return budget; }
    public LocalDate getStartDate() { return startDate; }
    public LocalDate getTargetWrapDate() { return targetWrapDate; }
    public String getStatus() { return status; }
}
