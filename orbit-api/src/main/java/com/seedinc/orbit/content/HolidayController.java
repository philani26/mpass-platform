package com.seedinc.orbit.content;

import com.seedinc.orbit.common.CrudController;

import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Public holidays (/holidays): everyone signed in can read; administrators edit. */
@RestController
@RequestMapping("/holidays")
public class HolidayController extends CrudController<Holiday> {

  public HolidayController(HolidayRepository repository) {
    super(repository, "Holiday", Sort.by("date"), "name");
  }

  @Override
  protected void apply(Holiday source, Holiday target) {
    target.setName(source.getName());
    target.setDate(source.getDate());
    target.setRecurring(source.isRecurring());
  }

  @Override
  @PreAuthorize("hasRole('ADMIN')")
  public Holiday create(Holiday body) {
    return super.create(body);
  }

  @Override
  @PreAuthorize("hasRole('ADMIN')")
  public Holiday update(long id, Holiday body) {
    return super.update(id, body);
  }

  @Override
  @PreAuthorize("hasRole('ADMIN')")
  public void delete(long id) {
    super.delete(id);
  }
}
