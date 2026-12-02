package repository.dbRepository;

import Domain.Entity;
import repository.Repository;
import util.Page;
import util.Pageable;
import util.Sort;

public interface PagingRepository<ID , E extends Entity<ID>> extends Repository<ID, E> {

    Page<E> findAllOnPage(Pageable pageable);

    Page<E> findAllOnPage(Pageable pageable, Sort sort);
}
