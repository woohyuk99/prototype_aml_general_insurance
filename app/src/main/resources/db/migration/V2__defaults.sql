insert into rule_setting (rule, threshold, enabled) values
    ('R01', 60, true), ('R02', 3000, true), ('R03', 28, true), ('R04', 1000, true), ('R05', 6, true),
    ('R06', 2000, true), ('R07', 70, true), ('R08', 2000, true), ('R09', 0, true);

insert into risk_weight (id, customer_type, country, product, channel) values (1, 30, 25, 30, 15);

-- 관보를 확인해 해마다 채운다. 대체공휴일과 임시공휴일도 넣는다.
insert into holiday (holiday_on, name) values
    (date '2026-12-25', '성탄절'),
    (date '2027-01-01', '신정');
