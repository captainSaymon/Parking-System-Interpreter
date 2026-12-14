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
    | ledDisplay
    | report
    | emergencyMode
    ;

setPrice
    : 'cena' INT 'za' 'godzinę' ';'
    ;

entryProcess
    : 's_in' 'ocr_in' 'wjazd' STRING 'czas' TIME
      'cap_check' 'bar_in_up' 'light_in_green' 'car_in' 'bar_in_down' 'light_in_red' ';'
    ;

sensorParking
    : 'miejsce' ID 'zajęte' 'przez' STRING 'sektor' ID ';'
    ;

paymentProcess
    : 'pay_scan' 'opłata' STRING 'czas' TIME ('zniżka' ID INT)? 'pay_exec' ';'
    ;

exitProcess
    : 's_out' 'ocr_out' 'val_check' 'bar_out_up' 'light_out_green' 'car_out' 'bar_out_down' 'light_out_red'
      'wyjazd' STRING 'czas' TIME ';'
    ;

ledDisplay
    : 'led_update' 'wyświetlacz' ('sektor' ID)? ';'
    ;

report
    : 'raport' ';'
    ;

emergencyMode
    : 'awaria' ('start' 'bar_all_up' 'light_all_green' | 'stop' 'bar_all_down' 'light_all_red') ';'
    ;

// ---------- LEXER ----------
STRING : '"' [a-zA-Z0-9 ]+ '"' ;
TIME   : '"' [0-9][0-9] ':' [0-9][0-9] ':' [0-9][0-9] '"' ;
ID     : [a-zA-Z_][a-zA-Z0-9_]* ;
INT    : [0-9]+ ;
WS     : [ \t\r\n]+ -> skip ;