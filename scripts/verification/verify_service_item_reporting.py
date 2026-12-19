"""Generate an isolated PostgreSQL regression transaction from the actual source queries."""
import re
from pathlib import Path

repo = Path(__file__).resolve().parents[2]
functions = (repo / "database/init-db/02-function.sql").read_text(encoding="utf-8")
dashboard = (repo / "src/main/java/com/alphawash/repository/DashboardRepository.java").read_text(encoding="utf-8")
sql = ["""
BEGIN;
CREATE SCHEMA reporting_regression;
SET LOCAL search_path TO reporting_regression;
CREATE TABLE orders(id int, code text, date timestamp, delete_flag boolean, payment_status text, total_price numeric);
CREATE TABLE order_detail(code text, order_code text, delete_flag boolean, vehicle_id uuid);
CREATE TABLE vehicle(id uuid, license_plate varchar);
CREATE TABLE order_service_dtl(code text, order_detail_code text, service_catalog_code varchar(20), delete_flag boolean, adjusted_price numeric, adjusted_price_flag boolean, quantity int);
CREATE TABLE service_type(code varchar(20), service_type_name varchar, delete_flag boolean);
CREATE TABLE service(code varchar(20), service_name varchar, service_type_code varchar(20), delete_flag boolean);
CREATE TABLE service_catalog(code varchar(20) UNIQUE, service_code varchar(20), price numeric, delete_flag boolean);
CREATE TABLE service_item(id uuid PRIMARY KEY, name varchar, category varchar, active boolean, delete_flag boolean);
INSERT INTO order_service_dtl VALUES ('OLD_ORPHAN','D1','MISSING_OLD',false,100,false,1);
ALTER TABLE order_service_dtl ADD CONSTRAINT fk_order_service_dtl_catalog FOREIGN KEY(service_catalog_code) REFERENCES service_catalog(code) NOT VALID;
"""]
# The migration must work twice on an existing schema, and add the missing category definition.
migration = (repo / "database/migrations/20261009_service_item_order_reporting.sql").read_text(encoding="utf-8")
migration = re.sub(r"^BEGIN;|^COMMIT;", "", migration, flags=re.M)
sql.extend([migration, migration])
sql.append("""
INSERT INTO orders VALUES (1,'PAID','2026-10-09',false,'DONE',1000),(2,'CANCELLED','2026-10-09',true,'DONE',9999),(3,'UNPAID','2026-10-09',false,'PENDING',9999);
INSERT INTO order_detail VALUES ('D1','PAID',false),('D2','CANCELLED',false),('D3','UNPAID',false),('D4','PAID',true);
INSERT INTO vehicle VALUES ('00000000-0000-0000-0000-000000000020','REGRESSION-01');
UPDATE order_detail SET vehicle_id = '00000000-0000-0000-0000-000000000020' WHERE code IN ('D1','D2','D4');
INSERT INTO service_type VALUES ('WASH','Legacy wash',false);
INSERT INTO service VALUES ('S1','Legacy wash','WASH',false);
INSERT INTO service_catalog VALUES ('SC1','S1',100,false);
INSERT INTO service_category(id,code,name) VALUES ('00000000-0000-0000-0000-000000000010','CUSTOM_DETAILING_LONG_CODE_WITH_32','Custom detailing');
INSERT INTO service_item VALUES
 ('00000000-0000-0000-0000-000000000001','Current SI','OTHER',true,false,'CUSTOM_DETAILING_LONG_CODE_WITH_32'),
 ('00000000-0000-0000-0000-000000000002','Archived SI','OTHER',false,true,null),
 ('00000000-0000-0000-0000-000000000003','Bonus SI','OTHER',true,false,'CUSTOM_DETAILING_LONG_CODE_WITH_32');
INSERT INTO order_service_dtl VALUES
 ('L1','D1','SC1',false,80,true,2),
 ('N1','D1','SI_00000000-0000-0000-0000-000000000001',false,200,false,3),
 ('N2','D1','SI_00000000-0000-0000-0000-000000000002',false,50,false,2),
 ('N3','D1','SI_00000000-0000-0000-0000-000000000003',false,0,false,1),
 ('C1','D2','SI_00000000-0000-0000-0000-000000000001',false,9999,false,1),
 ('U1','D3','SI_00000000-0000-0000-0000-000000000001',false,9999,false,1),
 ('D1','D4','SI_00000000-0000-0000-0000-000000000001',false,9999,false,1),
 ('D2','D1','SI_00000000-0000-0000-0000-000000000001',true,9999,false,1);
DO $$ BEGIN
    BEGIN
        INSERT INTO order_service_dtl(code,order_detail_code,service_catalog_code,delete_flag,quantity) VALUES ('BAD_LEGACY','D1','MISSING_NEW',false,1);
        RAISE EXCEPTION 'invalid legacy accepted';
    EXCEPTION WHEN foreign_key_violation THEN NULL; END;
    BEGIN
        INSERT INTO order_service_dtl(code,order_detail_code,service_catalog_code,delete_flag,quantity) VALUES ('BAD_SI','D1','SI_00000000-0000-0000-0000-000000000099',false,1);
        RAISE EXCEPTION 'missing service item accepted';
    EXCEPTION WHEN foreign_key_violation THEN NULL; END;
    BEGIN
        INSERT INTO order_service_dtl(code,order_detail_code,service_catalog_code,delete_flag,quantity) VALUES ('MALFORMED','D1','SI_not-a-uuid',false,1);
        RAISE EXCEPTION 'malformed service item UUID accepted';
    EXCEPTION WHEN invalid_text_representation THEN NULL; END;
    BEGIN
        DELETE FROM service_catalog WHERE code = 'SC1';
        RAISE EXCEPTION 'referenced catalog deletion accepted';
    EXCEPTION WHEN foreign_key_violation THEN NULL; END;
    BEGIN
        DELETE FROM service_item WHERE id = '00000000-0000-0000-0000-000000000001';
        RAISE EXCEPTION 'referenced SI deletion accepted';
    EXCEPTION WHEN foreign_key_violation THEN NULL; END;
    IF NOT EXISTS(SELECT 1 FROM order_service_dtl WHERE code = 'OLD_ORPHAN' AND legacy_catalog_code = 'MISSING_OLD' AND service_item_id IS NULL) THEN
        RAISE EXCEPTION 'legacy historical orphan was not retained'; END IF;
    IF NOT EXISTS(SELECT 1 FROM order_service_dtl WHERE code = 'N1' AND legacy_catalog_code IS NULL AND service_item_id = '00000000-0000-0000-0000-000000000001') THEN
        RAISE EXCEPTION 'SI generated parent mismatch'; END IF;
    INSERT INTO service_catalog VALUES ('SIX_OTHER','S1',100,false);
    INSERT INTO order_service_dtl(code,order_detail_code,service_catalog_code,delete_flag,quantity) VALUES ('EXACT_PREFIX','D1','SIX_OTHER',false,1);
    IF NOT EXISTS(SELECT 1 FROM order_service_dtl WHERE code = 'EXACT_PREFIX' AND legacy_catalog_code = 'SIX_OTHER' AND service_item_id IS NULL) THEN
        RAISE EXCEPTION 'prefix uses wildcard semantics'; END IF;
    DELETE FROM order_service_dtl WHERE code = 'EXACT_PREFIX';
    DELETE FROM service_catalog WHERE code = 'SIX_OTHER';
END $$;
""")
for name in ["get_daily_revenue_by_service_type_full_range", "get_favorite_service", "get_customer_vehicle_services_used_detail"]:
    match = re.search(r"CREATE OR REPLACE FUNCTION " + name + r"\(.*?\$\$ LANGUAGE plpgsql;", functions, re.S)
    assert match, name
    sql.append(match.group())

def assertion(query, predicate, label):
    sql.append(f"DO $$ BEGIN IF NOT COALESCE((SELECT {predicate} FROM ({query}) result),false) THEN RAISE EXCEPTION '{label}'; END IF; END $$;")

for method in ["getServiceRevenue", "getRevenueByCategory", "getTopServicesByCount", "getTopServicesByRevenue"]:
    method_text = dashboard.split(" " + method + "(", 1)[1]
    query = method_text.split('"""', 2)[1]
    query = query.replace(":p_start_date", "DATE '2026-10-09'").replace(":p_end_date", "DATE '2026-10-09'").replace(":limit", "10")
    sql.append(f"CREATE TEMP TABLE {method} AS {query};")
assertion("SELECT * FROM getServiceRevenue", "total = 860", "dashboard service amount")
assertion("SELECT sum(revenue) revenue, sum(cnt) cnt FROM getRevenueByCategory", "revenue = 900 AND cnt = 4", "category legacy gross and SI snapshot amounts")
assertion("SELECT * FROM getRevenueByCategory WHERE category = 'Custom detailing'", "revenue = 600 AND cnt = 2", "dynamic category name and bonus")
for method in ["getTopServicesByCount", "getTopServicesByRevenue"]:
    assertion(f"SELECT sum(revenue) revenue, sum(cnt) cnt FROM {method}", "revenue = 860 AND cnt = 4", method)
    assertion(f"SELECT * FROM {method} WHERE code = 'SI_00000000-0000-0000-0000-000000000002'", "revenue = 100 AND cnt = 1", method + " includes archived definition")
sql.append("CREATE TEMP TABLE daily AS SELECT * FROM get_daily_revenue_by_service_type_full_range('2026-10-09','2026-10-09','DONE');")
assertion("SELECT sum(net_revenue) net, sum(gross_revenue) gross, count(*) cnt FROM daily", "net = 860 AND gross = 900 AND cnt = 4", "daily mixed legacy and SI totals")
assertion("SELECT sum(net_revenue) revenue FROM daily WHERE service_type_code = 'CUSTOM_DETAILING_LONG_CODE_WITH_32' AND service_type_name = 'Custom detailing'", "revenue = 600", "dynamic category code not truncated")
assertion("SELECT count(*) cnt FROM get_daily_revenue_by_service_type_full_range('2026-10-10','2026-10-09','DONE')", "cnt = 0", "invalid date range")
assertion("SELECT sum(total_revenue) revenue, sum(usage_count) cnt FROM get_favorite_service('2026-10-09','2026-10-09')", "revenue = 800 AND cnt = 4", "favorite preserves legacy catalog sum and includes SI quantity")
sql.append("CREATE TEMP TABLE vehicle_history AS SELECT * FROM get_customer_vehicle_services_used_detail('REGRESSION-01');")
assertion("SELECT count(*) cnt FROM vehicle_history", "cnt = 4", "vehicle history excludes cancelled order and deleted details/lines")
assertion("SELECT count(*) cnt FROM vehicle_history WHERE service_name = 'Legacy wash'", "cnt = 1", "legacy vehicle service retained")
assertion("SELECT count(*) cnt FROM vehicle_history WHERE service_name = 'Current SI'", "cnt = 1", "SI vehicle service visible")
assertion("SELECT count(*) cnt FROM vehicle_history WHERE service_name = 'Archived SI'", "cnt = 1", "historical inactive/deleted SI vehicle service visible")
sql.append("SELECT 'REPORTING_REGRESSION_PASS' AS result; ROLLBACK;")
import sys
output = Path(sys.argv[1]) if len(sys.argv) > 1 else Path(__file__).with_suffix(".sql")
output.write_text("\n\n".join(sql), encoding="utf-8")
print(output)
