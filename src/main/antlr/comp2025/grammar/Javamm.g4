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
    : (importDecl)* classDecl EOF
    ;

importDecl
    : IMPORT name=ID ( '.' ID )* ';'
    ;

classDecl
    : CLASS name=ID ( EXTENDS ID )? '{' ( varDecl )* ( methodDecl )* '}'
    ;

varDecl
    : type name=ID ';'
    ;

methodDecl locals[boolean isPublic=false]
    : (PUBLIC {$isPublic=true;})? type name=ID '(' ( param ( ',' param )* )? ')'
        '{' ( varDecl )* ( stmt )* rStmt '}'
    | (PUBLIC)? STATIC type name=MAIN '(' param ')' '{' ( varDecl )* ( stmt )* '}' //TODO::VER SE O STATIC INT É PERMITIDO
    ;

param
    :type name=ID #Parameter
    ;

type
    : array= INT '[' ']'
    | array= STRING '[' ']'
    | INT '...'
    | typeName=BOOLEAN
    | typeName=STRING
    | typeName=INT
    | typeName=ID
    | typeName=VOID
    ;

stmt
    :'{' ( stmt )* '}' #Closure
    | IF '(' expr ')' stmt ELSE stmt #ConditionalStmt
    | WHILE '(' expr ')' stmt #WhileStmt
    | expr ';' #Expression
    | name=ID '=' value=expr ';' #AssignStmt
    | array=ID '[' size=expr ']' '=' value=expr ';' #ArrayAssignStmt
    ;

expr
    : expr op= ( '*' | '/' ) expr #BinaryOp
    | expr op= ( '+' | '-' ) expr #BinaryOp
    | expr op= '<' expr  #BinaryOp
    | expr op= '&&' expr #BinaryOp
    | expr '[' expr ']' #ArrayAccess
    | expr '.' LENGTH #LengthAccess
    | expr '.' ID '(' ( expr ( ',' expr )* )? ')' #MethodCall
    | NEW INT '[' expr ']' #ArrayCreation
    | NEW name=ID '(' ')' #ObjectCreation
    | '!' expr #UnaryOp
    | '(' expr ')' #Parenthesized
    | '[' ( expr ( ',' expr )* )? ']' #ArrayLiteral
    | value=INTEGER #Integer
    | TRUE #BooleanLiteral
    | FALSE #BooleanLiteral
    | name=ID #Identifier
    | THIS #ThisReference
    ;

rStmt
    : RETURN expr ';' #ReturnStmt
    ;