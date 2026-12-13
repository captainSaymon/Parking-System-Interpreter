grammar Parking;

// ---------- PARSER ----------
start
    : statement+ EOF
    ;

statement
    : setPrice
    | entryProcess
    | sensorParking
    | paymentProcess
    | exitProcess
    ;

setPrice
    : 'cena' INT 'za' 'godzinę' ';'
    ;

entryProcess
    : 's_in' 'ocr_in' 'wjazd' STRING 'czas' TIME
      'cap_check' 'bar_in_up' 'car_in' 'bar_in_down' ';'
    ;

sensorParking
    : 'miejsce' ID 'zajęte' 'przez' STRING 'sektor' ID ';'
    ;

paymentProcess
    : 'pay_scan' 'opłata' STRING 'czas' TIME ('zniżka' ID INT)? 'pay_exec' ';'
    ;

exitProcess
    : 's_out' 'ocr_out' 'val_check' 'bar_out_up' 'car_out' 'bar_out_down'
      'wyjazd' STRING 'czas' TIME ';'
    ;

// ---------- LEXER ----------
STRING : '"' [a-zA-Z0-9 ]+ '"' ;
TIME   : '"' [0-9][0-9] ':' [0-9][0-9] ':' [0-9][0-9] '"' ;
ID     : [a-zA-Z_][a-zA-Z0-9_]* ;
INT    : [0-9]+ ;
WS     : [ \t\r\n]+ -> skip ;