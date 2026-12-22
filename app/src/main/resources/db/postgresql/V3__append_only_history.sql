-- 처리 이력은 추가만 할 수 있다. 수정과 삭제를 DB에서 막는다.
create function forbid_change() returns trigger language plpgsql as $$
begin
    raise exception '% 테이블은 수정하거나 지울 수 없습니다', tg_table_name;
end $$;

create trigger tr_history_append_only before update or delete on aml_case_history
    for each row execute function forbid_change();
create trigger tr_ctr_append_only before update or delete on ctr_report
    for each row execute function forbid_change();
