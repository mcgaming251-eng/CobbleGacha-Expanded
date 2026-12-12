COPY (
    SELECT player, revision, data
    FROM cobblegacha_wallet
    WHERE network = :'network'
    ORDER BY player
) TO STDOUT WITH (FORMAT csv, HEADER true);
