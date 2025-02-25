grammar Javamm;

@header {
    package pt.up.fe.comp2025;
}

CLASS : 'class' ;
INT : 'int' ;
PUBLIC : 'public' ;
RETURN : 'return' ;
IMPORT : 'import' ;
EXTENDS : 'extends' ;
MAIN : 'main' ;
STATIC : 'static' ;
VOID : 'void' ;
STRING : 'String' ;
NEW : 'new' ;
WHILE : 'while' ;
IF : 'if' ;
ELSE : 'else' ;
BOOLEAN : 'boolean' ;
LENGTH : 'length' ;
TRUE : 'true' ;
FALSE : 'false' ;
THIS : 'this' ;


INTEGER :  '0' | [1-9][0-9]* ;
ID : [a-zA-Z$_][a-zA-Z$_0-9]*;

WS : ([ \t\n\r\f]+ | '//'.*?[\n] | '/*'.*?'*/') -> skip ;


program
    : (importDeclaration)* classDeclaration EOF
    ;

importDeclaration
    : IMPORT ID ( '.' ID )* ';'
    ;
classDeclaration
    : CLASS ID ( EXTENDS ID )? '{' ( varDeclaration )* ( methodDeclaration )* '}'
    ;
varDeclaration
    : type ID ';'
    ;
methodDeclaration locals[boolean isPublic=false]
    : (PUBLIC {$isPublic=true;})? type ID '(' ( type ID ( ',' type ID )* )? ')' '{' ( varDeclaration
)* ( statement )* RETURN expression ';' '}'
| (PUBLIC)? STATIC VOID MAIN '(' STRING '[' ']' ID ')' '{' ( varDeclaration
)* ( statement )* '}'
    ;
type
    :INT '[' ']'
    | INT '...'
    | BOOLEAN
    | INT
    | ID
    ;
statement
    :'{' ( statement )* '}'
    | IF '(' expression ')' statement ELSE statement
    | WHILE '(' expression ')' statement
    | expression ';'
    | ID '=' expression ';'
    | ID '[' expression ']' '=' expression ';'
    ;
expression
    : expression ('&&' | '<' | '+' | '-' | '*' | '/' ) expression
    | expression '[' expression ']'
    | expression '.' LENGTH
    | expression '.' ID '(' ( expression ( ',' expression )* )? ')'
    | NEW INT '[' expression ']'
    | NEW ID '(' ')'
    | '!' expression
    | '(' expression ')'
    | '[' ( expression ( ',' expression )* )? ']'
    | INTEGER
    | TRUE
    | FALSE
    | ID
    | THIS
    ;