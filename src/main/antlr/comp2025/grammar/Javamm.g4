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
    : (importDecl)* classNode=classDecl EOF
    ;

importDecl
    : IMPORT packageName+=ID ( '.' packageName+=ID )* ';'
    ;

classDecl
    : CLASS name=ID ( EXTENDS superName=ID )? '{' ( varDecl )* ( methodDecl )* '}'
    ;

varDecl
    : typeNode=type name=ID ';'
    ;

methodDecl locals[boolean isPublic=false, boolean isStatic=false]
    : (PUBLIC {$isPublic=true;})? returnType=type name=ID '(' ( param ( ',' param )* )? ')'
        '{' ( varDecl )* ( stmt )* stmt '}'
    | (PUBLIC {$isPublic=true;})? STATIC {$isStatic=true;} returnType=type name=MAIN '(' STRING '[' ']' ID ')' '{' ( varDecl )* ( stmt )* '}'
    ;

param
    :typeNode=type name=ID #Parameter
    ;

type locals[boolean isArray=false, boolean isVarArg=false]
    : name=INT '[' ']' {$isArray=true;}
    | name=STRING '[' ']' {$isArray=true;}
    | name=INT '...' {$isArray=true; $isVarArg=true;}
    | name=BOOLEAN
    | name=INT
    | name=STRING
    | name=ID
    | name=VOID
    ;

stmt
    :'{' ( stmt )* '}' #ScopeStmt
    | IF '(' cond=expr ')' then=stmt ELSE elseStmt=stmt #IfStmt
    | WHILE '(' cond=expr ')' body=stmt #WhileStmt
    | expr ';' #ExprStmt
    | expr '[' expr ']' '=' expr ';' #ArrayAssignStmt
    | expr '=' expr ';' #AssignStmt
    | RETURN expr ';' #ReturnStmt
    ;

expr
    : '(' expr ')' #Parenthesized
    | expr '[' expr ']' #ArrayAccess
    | NEW name=ID '(' ')' #NewClass
    | NEW INT '[' expr ']' #NewArray
    | expr '.' call=ID '(' ( expr ( ',' expr )* )? ')' #MethodCall
    | expr '.' LENGTH #ArrayLength
    | '!' expr #Not
    | expr op= ( '*' | '/' ) expr #BinaryExpr
    | expr op= ( '+' | '-' ) expr #BinaryExpr
    | expr op= '<' expr  #BinaryExpr
    | expr op= '&&' expr #BinaryExpr
    | '[' ( expr ( ',' expr )* )? ']' #ArrayLiteral
    | value=INTEGER #IntegerLiteral
    | value=TRUE #BooleanLiteral
    | value=FALSE #BooleanLiteral
    | name=ID #VarRefExpr
    | THIS #This
    ;