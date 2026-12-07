DELETE
FROM public.ledger_account
WHERE currency NOT IN ('EUR', 'USD');