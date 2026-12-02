package seminar8.repository;

import seminar8.domain.Movie;
import seminar8.util.Page;
import seminar8.util.Pageable;
import seminar8.util.Sort;

import java.util.List;

public interface MovieRepository extends PagingRepository<Long, Movie> {
    List<Integer> getYears();
}
